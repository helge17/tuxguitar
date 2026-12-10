package app.tuxguitar.print.advanced;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;

import app.tuxguitar.graphics.control.TGController;
import app.tuxguitar.graphics.control.TGLayout;
import app.tuxguitar.graphics.control.TGLyricImpl;
import app.tuxguitar.graphics.control.TGMeasureImpl;
import app.tuxguitar.graphics.control.TGTrackImpl;
import app.tuxguitar.graphics.control.TGTrackSpacing;
import app.tuxguitar.graphics.control.print.TGPrintDocument;
import app.tuxguitar.graphics.control.print.TGPrintSettings;
import app.tuxguitar.song.models.TGMeasureHeader;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGString;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.ui.resource.UIFont;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.resource.UIRectangle;
import app.tuxguitar.ui.resource.UIResourceFactory;
import app.tuxguitar.util.TGMessagesManager;
import app.tuxguitar.util.TGMusicKeyUtils;

/**
 * Print layout with page header/footer templates, configurable margins,
 * page numbering (with start offset and total pages), watermark support and
 * optional multiple tracks per page.
 */
public class PrintAdvancedLayout extends TGLayout {

	private static final int ALIGN_LEFT = 0;
	private static final int ALIGN_CENTER = 1;
	private static final int ALIGN_RIGHT = 2;

	private TGPrintSettings settings;
	private PrintAdvancedSettings advanced;
	private TGPrintDocument document;

	private int page;
	private int totalPages;
	private boolean dryRun;

	private float cursorY;
	private boolean pageHasContent;
	private float titleOffsetOnPage;

	private UIFont titleFont;
	private UIFont artistFont;
	private UIFont albumFont;
	private UIFont infoFont;
	private UIFont templateFont;
	private UIFont[] headerFonts = new UIFont[PrintAdvancedSettings.HEADER_LINE_COUNT];
	private UIFont watermarkFont;

	public PrintAdvancedLayout(TGController controller, TGPrintSettings settings, PrintAdvancedSettings advanced) {
		super(controller, settings.getStyle());

		this.settings = settings;
		this.advanced = advanced;
	}

	public int getMode() {
		return 0;
	}

	public void makeDocument(TGPrintDocument document) {
		this.document = document;

		// first pass: measure only, to know the total amount of pages
		this.totalPages = this.countPages();

		document.start();
		this.paint(document.getPainter(), null, document.getMargins().getLeft(), document.getMargins().getTop());
		document.finish();
	}

	private int countPages() {
		this.dryRun = true;
		this.totalPages = 0;
		this.paint(null, null, 0f, 0f);
		this.dryRun = false;

		return this.totalPages;
	}

	public void paintSong(UIPainter painter, UIRectangle clientArea, float fromX, float fromY) {
		this.setWidth(0);
		this.setHeight(0);

		this.page = 0;
		this.cursorY = this.getContentTop();
		this.pageHasContent = false;

		this.openPage();

		List<TGTrackImpl> tracks = this.getPrintableTracks();
		for (TGTrackImpl track : tracks) {
			if (this.pageHasContent && this.advanced.isPageBreakPerTrack()) {
				this.closePageAndStartNew(painter);
			}
			this.paintTrack(painter, track);
			this.pageHasContent = true;
		}

		this.paintFooter(painter);
		this.closePage();

		this.totalPages = this.page;
		this.setHeight(this.cursorY);
	}

	private List<TGTrackImpl> getPrintableTracks() {
		List<TGTrackImpl> tracks = new ArrayList<TGTrackImpl>();
		Iterator<TGTrack> it = this.getSong().getTracks();
		while (it.hasNext()) {
			TGTrackImpl track = (TGTrackImpl) it.next();
			if (this.settings.getTrackNumber() < 0 || track.getNumber() == this.settings.getTrackNumber()) {
				tracks.add(track);
			}
		}
		return tracks;
	}

	private void paintTrack(UIPainter painter, TGTrackImpl track) {
		this.titleOffsetOnPage = 0f;
		if (!this.pageHasContent) {
			float titleHeight = this.paintTitleBlock(painter);
			this.cursorY += titleHeight;
			this.titleOffsetOnPage = titleHeight;
		}
		this.cursorY += this.paintTrackBlock(painter, track);

		((TGLyricImpl) track.getLyrics()).start(this.getSkippedBeats(track));

		TGTrackSpacing ts = new TGTrackSpacing(this);
		TempLine line = this.getTempLines(track, (this.settings.getFromMeasure() - 1), ts);
		while (!line.measures.isEmpty()) {
			this.configureSpacing(ts, line, track);
			float lineHeight = ts.getSize();

			if ((this.cursorY + lineHeight + this.getTrackSpacing()) > this.getContentBottom()) {
				this.closePageAndStartNew(painter);
				if (this.advanced.isRepeatTitleOnNewPage()) {
					this.cursorY += this.paintTitleBlock(painter);
				}
			}

			this.paintLine(track, line, painter, this.getContentLeft(), this.cursorY, ts);

			this.cursorY += Math.round(lineHeight + this.getTrackSpacing() + 0.5f);

			ts = new TGTrackSpacing(this);
			line = this.getTempLines(track, (line.lastIndex + 1), ts);
		}
	}

	private void configureSpacing(TGTrackSpacing ts, TempLine line, TGTrackImpl track) {
		int style = this.getStyle();

		ts.setSize(TGTrackSpacing.POSITION_SCORE_MIDDLE_LINES, ((style & DISPLAY_SCORE) != 0 ? (this.getScoreLineSpacing() * 5) : 0));
		if ((style & DISPLAY_SCORE) != 0) {
			ts.setSize(TGTrackSpacing.POSITION_SCORE_UP_LINES, Math.abs(line.minY));
			if (line.maxY > track.getScoreHeight()) {
				ts.setSize(TGTrackSpacing.POSITION_SCORE_DOWN_LINES, (line.maxY - track.getScoreHeight()));
			}
		}
		if ((style & DISPLAY_TABLATURE) != 0) {
			ts.setSize(TGTrackSpacing.POSITION_TABLATURE_TOP_SEPARATOR, ((style & DISPLAY_SCORE) != 0 ? this.getMinScoreTabSpacing() : Math.max(Math.abs(line.minY), this.getStringSpacing())));
			ts.setSize(TGTrackSpacing.POSITION_TABLATURE, ((style & DISPLAY_SCORE) != 0 ? track.getTabHeight() + this.getStringSpacing() + 1 : Math.max(line.maxY, track.getTabHeight() + this.getStringSpacing() + 1)));
		}
		ts.setSize(TGTrackSpacing.POSITION_LYRIC, 10);

		this.checkDefaultSpacing(ts);
	}

	public void paintLine(TGTrackImpl track, TempLine line, UIPainter painter, float fromX, float fromY, TGTrackSpacing ts) {
		float posX = fromX;
		float posY = fromY;
		float width = 0;

		float defaultMeasureSpacing = 0;
		if (line.fullLine && line.measures.size() > 0) {
			float diff = (this.getMaxWidth() - line.tempWidth);
			if (diff != 0) {
				defaultMeasureSpacing = diff / line.measures.size();
			}
		}

		float measureSpacing = defaultMeasureSpacing;

		for (int i = 0; i < line.measures.size(); i++) {
			int index = line.measures.get(i).intValue();
			TGMeasureImpl currMeasure = (TGMeasureImpl) track.getMeasure(index);

			currMeasure.setPosX(posX);
			currMeasure.setPosY(posY);
			currMeasure.setTs(ts);
			currMeasure.setLastOfLine(i == line.measures.size() - 1);

			((TGLyricImpl) track.getLyrics()).setCurrentMeasure(currMeasure);

			currMeasure.setFirstOfLine(i == 0);

			float measureWidth = currMeasure.getWidth(this);
			float measureWidthWithSpacing = (this.isBufferEnabled() ? Math.round(measureWidth + measureSpacing) : (measureWidth + measureSpacing));
			float measureSpacingAfterRound = (measureWidthWithSpacing - measureWidth);

			if (!this.dryRun && this.isPagePaintable()) {
				this.paintMeasure(currMeasure, painter, measureSpacingAfterRound);
				((TGLyricImpl) track.getLyrics()).paintCurrentNoteBeats(painter, this, currMeasure, posX, posY);
			}

			posX += measureWidthWithSpacing;
			width += measureWidthWithSpacing;
			measureSpacing = (defaultMeasureSpacing + (measureSpacing - measureSpacingAfterRound));
		}

		this.setWidth(Math.max(this.getWidth(), width));
	}

	/** Song level title block, printed below the page header. */
	private float paintTitleBlock(UIPainter painter) {
		if (!this.advanced.isTitleBlockEnabled()) {
			return 0f;
		}

		TGSong song = this.getSong();
		float offset = 0f;
		float x = this.getContentLeft();
		float y = this.getContentTop();
		boolean drawable = (painter != null && this.isPagePaintable());
		float fmTopLine = (drawable ? painter.getFMTopLine() : 0f);

		String songName = song.getName();
		String artistName = song.getArtist();
		String albumName = song.getAlbum();
		String releaseYear = song.getDate();
		String songAuthor = song.getAuthor();
		String copyright = song.getCopyright();
		String transcriber = song.getTranscriber();
		String tabCreator = song.getWriter();

		if (this.hasText(songName)) {
			if (drawable) {
				painter.setFont(this.getTitleFont());
				painter.drawString(songName, (x + this.getCenter(painter, songName)), (fmTopLine + y + Math.round(offset)));
			}
			offset += (20.0f * this.getScale());
		}

		if (this.hasText(artistName)) {
			if (drawable) {
				painter.setFont(this.getArtistFont());
				painter.drawString(artistName, x + this.getCenter(painter, artistName), fmTopLine + y + Math.round(offset));
			}
			offset += 20.0f * this.getScale();
		}

		if (this.hasText(albumName) || this.hasText(releaseYear)) {
			String text = "";
			if (this.hasText(albumName)) {
				text += TGMessagesManager.getProperty("composition.album") + " " + albumName + " ";
			}
			if (this.hasText(releaseYear)) {
				text += "(" + releaseYear + ")";
			}
			if (drawable) {
				painter.setFont(this.getAlbumFont());
				painter.drawString(text, x + this.getCenter(painter, text), fmTopLine + y + Math.round(offset));
			}
			offset += 20.0f * this.getScale();
		}

		if (this.hasText(songAuthor)) {
			String text = TGMessagesManager.getProperty("composition.author") + " " + songAuthor;
			if (drawable) {
				painter.setFont(this.getInfoFont());
				painter.drawString(text, x + this.getRight(painter, text), fmTopLine + y + Math.round(offset));
			}
			offset += 10.0f * this.getScale();
		}

		if (this.hasText(copyright)) {
			String text = TGMessagesManager.getProperty("composition.copyright") + " " + copyright;
			if (drawable) {
				painter.setFont(this.getInfoFont());
				painter.drawString(text, x + this.getRight(painter, text), fmTopLine + y + Math.round(offset));
			}
			offset += 10.0f * this.getScale();
		}

		if (this.hasText(transcriber)) {
			String text = TGMessagesManager.getProperty("composition.transcriber") + " " + transcriber;
			if (drawable) {
				painter.setFont(this.getInfoFont());
				painter.drawString(text, x + this.getRight(painter, text), fmTopLine + y + Math.round(offset));
			}
			offset += 10.0f * this.getScale();
		}

		if (this.hasText(tabCreator)) {
			String text = TGMessagesManager.getProperty("composition.writer") + " " + tabCreator;
			if (drawable) {
				painter.setFont(this.getInfoFont());
				painter.drawString(text, x + this.getRight(painter, text), fmTopLine + y + Math.round(offset));
			}
			offset += 20.0f * this.getScale();
		}

		return offset;
	}

	/** Track header: track name + tuning. */
	private float paintTrackBlock(UIPainter painter, TGTrack track) {
		float offset = 0f;
		float x = this.getContentLeft();
		float y = this.getContentTop();
		float fmTopLine = (painter != null ? painter.getFMTopLine() : 0f);

		String trackName = track.getName();
		if (this.advanced.isPrintTrackName() && this.hasText(trackName)) {
			String text = TGMessagesManager.getProperty("track") + " " + trackName;
			if (!this.dryRun) {
				painter.setFont(this.getInfoFont());
				painter.drawString(text, x + this.getCenter(painter, text), fmTopLine + y + Math.round(this.titleOffsetOnPage));
			}
			offset += 20.0f * this.getScale();
		}

		if (this.advanced.isPrintTuning() && !track.isPercussion() && ((this.getStyle() & DISPLAY_TABLATURE) != 0)) {
			String tuning = this.getStringsTuningLabel(track);
			if (this.hasText(tuning)) {
				String text = TGMessagesManager.getProperty("tuning") + ": " + tuning;
				if (!this.dryRun) {
					painter.setFont(this.getInfoFont());
					painter.drawString(text, x, fmTopLine + y + Math.round(this.titleOffsetOnPage + offset));
				}
				offset += 20.0f * this.getScale();
			}
		}

		return offset;
	}

	private String getStringsTuningLabel(TGTrack track) {
		List<TGString> strings = track.getStrings();
		if (strings == null || strings.isEmpty()) {
			return null;
		}
		StringBuilder label = new StringBuilder();
		for (int i = strings.size() - 1; i >= 0; i--) {
			String noteName = TGMusicKeyUtils.sharpNoteName(strings.get(i).getValue());
			if (noteName != null && noteName.length() > 0) {
				if (label.length() > 0) {
					label.append(' ');
				}
				label.append(noteName);
			}
		}
		return label.toString();
	}

	/** Page header: one line per configured header line, each with its own font and alignment. */
	private void paintHeaderTemplates(UIPainter painter) {
		if (this.dryRun || !this.advanced.hasHeader() || !this.isPagePaintable()) {
			return;
		}

		float scale = this.getScale();
		float x = this.getContentLeft() + (this.advanced.getHeaderOffsetX() * scale);
		float y = this.document.getMargins().getTop() + (this.advanced.getHeaderOffsetY() * scale);
		float fmTopLine = painter.getFMTopLine();
		float spacing = (this.advanced.getHeaderLineSpacing() * scale);

		int displayPage = this.getDisplayPage();
		int displayPages = this.getDisplayPages();

		List<PrintAdvancedSettings.HeaderLine> lines = this.advanced.getHeaderLines();
		float cursor = y;
		for (int i = 0; i < lines.size(); i++) {
			PrintAdvancedSettings.HeaderLine line = lines.get(i);
			if (!line.isPrintable()) {
				continue;
			}
			String text = this.format(line.getText(), displayPage, displayPages);
			if (!this.hasText(text)) {
				continue;
			}

			painter.setFont(this.getHeaderFont(i));
			this.drawSlot(painter, text, x, (fmTopLine + cursor), line.getAlign());
			cursor += (this.getHeaderLineHeight(i) + spacing);
		}
	}

	private List<PrintAdvancedSettings.HeaderLine> getPrintedHeaderLines() {
		List<PrintAdvancedSettings.HeaderLine> result = new ArrayList<PrintAdvancedSettings.HeaderLine>();
		for (PrintAdvancedSettings.HeaderLine line : this.advanced.getHeaderLines()) {
			if (line.isPrintable()) {
				result.add(line);
			}
		}
		return result;
	}
	private int getDisplayPage() {
		return (this.advanced.getPageNumberStart() + this.page - 1);
	}

	private int getDisplayPages() {
		return (this.advanced.getPageNumberStart() + Math.max(this.totalPages, this.page) - 1);
	}

	private void paintFooter(UIPainter painter) {
		if (!this.isPagePaintable()) {
			return;
		}

		int displayPage = this.getDisplayPage();
		int displayPages = this.getDisplayPages();

		float x = this.getContentLeft();
		float y = (this.document.getSize().getHeight() - this.document.getMargins().getBottom() - this.getFooterBlockHeight());
		float fmTopLine = (painter != null ? painter.getFMTopLine() : 0f);

		if (!this.dryRun) {
			painter.setBackground(this.getLightColor(this.getResources().getBackgroundColor()));
			painter.setForeground(this.getDarkColor(this.getResources().getForegroundColor()));
			painter.setFont(this.getTemplateFont());

			if (this.advanced.hasFooter()) {
				this.drawSlot(painter, this.format(this.advanced.getFooterLeft(), displayPage, displayPages), x, fmTopLine + y, ALIGN_LEFT);
				this.drawSlot(painter, this.format(this.advanced.getFooterCenter(), displayPage, displayPages), x, fmTopLine + y, ALIGN_CENTER);
				this.drawSlot(painter, this.format(this.advanced.getFooterRight(), displayPage, displayPages), x, fmTopLine + y, ALIGN_RIGHT);
			} else {
				this.drawSlot(painter, String.valueOf(displayPage), x, fmTopLine + y, ALIGN_RIGHT);
			}
		}
	}

	private void drawSlot(UIPainter painter, String text, float x, float y, int align) {
		if (!this.hasText(text)) {
			return;
		}
		float textX = x;
		if (align == ALIGN_CENTER) {
			textX = (x + this.getCenter(painter, text));
		} else if (align == ALIGN_RIGHT) {
			textX = (x + this.getRight(painter, text));
		}
		painter.drawString(text, textX, y);
	}

	private String format(String template, int page, int pages) {
		if (!this.hasText(template)) {
			return "";
		}

		String text = template;
		text = this.replace(text, "%{page}", String.valueOf(page));
		text = this.replace(text, "%{pages}", String.valueOf(pages));
		text = this.replace(text, "%{title}", this.nullSafe(this.getSong().getName()));
		text = this.replace(text, "%{artist}", this.nullSafe(this.getSong().getArtist()));
		text = this.replace(text, "%{album}", this.nullSafe(this.getSong().getAlbum()));
		text = this.replace(text, "%{author}", this.nullSafe(this.getSong().getAuthor()));
		text = this.replace(text, "%{copyright}", this.nullSafe(this.getSong().getCopyright()));
		text = this.replace(text, "%{transcriber}", this.nullSafe(this.getSong().getTranscriber()));
		text = this.replace(text, "%{date}", String.valueOf(Calendar.getInstance().get(Calendar.YEAR)));

		TGTrack track = this.getFirstPrintedTrack();
		if (track != null) {
			text = this.replace(text, "%{track}", this.nullSafe(track.getName()));
		} else {
			text = this.replace(text, "%{track}", "");
		}

		return text;
	}

	private TGTrack getFirstPrintedTrack() {
		List<TGTrackImpl> tracks = this.getPrintableTracks();
		return (tracks.isEmpty() ? null : tracks.get(0));
	}

	private String replace(String text, String key, String value) {
		int index = text.indexOf(key);
		while (index >= 0) {
			text = (text.substring(0, index) + value + text.substring(index + key.length()));
			index = text.indexOf(key, index + value.length());
		}
		return text;
	}

	private void paintWatermark(UIPainter painter) {
		if (this.dryRun || !this.advanced.hasWatermark() || !this.isPagePaintable()) {
			return;
		}

		String text = this.format(this.advanced.getWatermarkText(), this.page, this.totalPages);
		if (!this.hasText(text)) {
			return;
		}

		int alpha = Math.max(0, Math.min(100, this.advanced.getWatermarkOpacity()));
		if (alpha == 0) {
			return;
		}

		painter.setFont(this.getWatermarkFont());
		painter.setForeground(this.getResources().getForegroundColor());
		painter.setAlpha(Math.round(255f * alpha / 100f));

		float stepX = (this.getMaxWidth() * 0.55f);
		float stepY = (this.getMaxHeight() * 0.28f);
		float startX = this.getContentLeft() + 10f;
		float startY = this.getContentTop() + stepY;

		for (float y = startY; y < this.getContentBottom(); y += stepY) {
			for (float x = startX; (x + painter.getFMWidth(text)) < (this.getContentLeft() + this.getMaxWidth()); x += stepX) {
				painter.drawString(text, x, y);
			}
		}

		painter.setAlpha(255);
	}

	private void openPage() {
		this.page++;
		if (this.isPagePaintable()) {
			if (!this.dryRun) {
				this.document.pageStart();

				this.fillBackground(this.document.getPainter());
				this.paintWatermark(this.document.getPainter());
				this.paintHeaderTemplates(this.document.getPainter());
			}
		}
	}

	private void closePage() {
		if (this.isPagePaintable() && !this.dryRun) {
			this.document.pageFinish();
		}
	}

	private void closePageAndStartNew(UIPainter painter) {
		this.paintFooter(painter);
		this.closePage();

		this.openPage();
		this.cursorY = this.getContentTop();
		this.titleOffsetOnPage = 0f;
		this.pageHasContent = false;
	}

	private boolean isPagePaintable() {
		return (this.document != null && this.document.isPaintable(this.page));
	}

	public boolean isPaintable(int page) {
		return (this.document != null && this.document.isPaintable(page));
	}

	public void fillBackground(UIPainter painter, UIRectangle area) {
		if (!this.document.isTransparentBackground()) {
			super.fillBackground(painter, area);
		}
	}

	public void fillBackground(UIPainter painter) {
		if (!this.document.isTransparentBackground()) {
			this.fillBackground(painter, new UIRectangle(this.document.getSize()));
		}
	}

	private float getHeaderLineHeight(int index) {
		float size = this.advanced.getHeaderLines().get(index).getFontSize();
		return Math.max(9f, (size * 1.35f * this.getScale()));
	}

	private float getHeaderBlockHeight() {
		List<PrintAdvancedSettings.HeaderLine> all = this.advanced.getHeaderLines();
		float scale = this.getScale();
		float spacing = (this.advanced.getHeaderLineSpacing() * scale);
		float height = 0f;
		int count = 0;
		for (int i = 0; i < all.size(); i++) {
			if (!all.get(i).isPrintable()) {
				continue;
			}
			if (count > 0) {
				height += spacing;
			}
			height += this.getHeaderLineHeight(i);
			count++;
		}
		if (count == 0) {
			return 0f;
		}

		// a positive vertical offset pushes the header down, so it also needs more room
		return height + Math.max(0f, (this.advanced.getHeaderOffsetY() * scale));
	}

	private float getFooterBlockHeight() {
		return (this.advanced.hasFooter() ? (14f * this.getScale()) : 0f);
	}

	public float getContentLeft() {
		return this.document.getMargins().getLeft();
	}

	public float getContentTop() {
		return (this.document.getMargins().getTop() + this.getHeaderBlockHeight() + this.getScale());
	}

	public float getContentBottom() {
		return (this.document.getSize().getHeight() - this.document.getMargins().getBottom() - this.getFooterBlockHeight() - this.getScale());
	}

	public float getMaxWidth() {
		return (this.document.getSize().getWidth() - this.document.getMargins().getLeft() - this.document.getMargins().getRight() - this.getScale());
	}

	public float getMaxHeight() {
		return (this.getContentBottom() - this.getContentTop());
	}

	public boolean isFirstMeasure(TGMeasureHeader mh) {
		return (mh.getNumber() == this.settings.getFromMeasure());
	}

	public boolean isLastMeasure(TGMeasureHeader mh) {
		return (mh.getNumber() == this.settings.getToMeasure());
	}

	public boolean isPlayModeEnabled() {
		return false;
	}

	private float getCenter(UIPainter painter, String text) {
		return ((this.getMaxWidth() - painter.getFMWidth(text)) / 2);
	}

	private float getRight(UIPainter painter, String text) {
		return ((this.getMaxWidth() - painter.getFMWidth(text)));
	}

	private TempLine getTempLines(TGTrack track, int fromIndex, TGTrackSpacing ts) {
		TempLine line = new TempLine();
		int measureCount = track.countMeasures();
		boolean lineBreak = false;

		for (int measureIdx = fromIndex; measureIdx < measureCount; measureIdx++) {
			TGMeasureImpl measure = (TGMeasureImpl) track.getMeasure(measureIdx);
			if (measure.getNumber() >= this.settings.getFromMeasure() && measure.getNumber() <= this.settings.getToMeasure()) {

				line.fullLine = ((line.tempWidth + measure.getWidth(this)) >= this.getMaxWidth());
				if (line.fullLine || lineBreak) {
					if (line.measures.isEmpty()) {
						this.addToTempLine(line, ts, measure, measureIdx);
					}
					return line;
				}

				this.addToTempLine(line, ts, measure, measureIdx);
				if ((measureIdx + 1) < measureCount) {
					lineBreak = ((TGMeasureImpl) track.getMeasure(measureIdx + 1)).isLineBreak();
				}
			}
		}

		return line;
	}

	private void addToTempLine(TempLine line, TGTrackSpacing ts, TGMeasureImpl measure, int measureIdx) {
		line.tempWidth += measure.getWidth(this);
		line.maxY = (measure.getMaxY() > line.maxY ? measure.getMaxY() : line.maxY);
		line.minY = (measure.getMinY() < line.minY ? measure.getMinY() : line.minY);

		line.addMeasure(measureIdx);
		measure.registerSpacing(this, ts);
	}

	private int getSkippedBeats(TGTrack track) {
		int beats = 0;
		for (int i = 0; i < (this.settings.getFromMeasure() - 1); i++) {
			TGMeasureImpl measure = (TGMeasureImpl) track.getMeasure(i);
			beats += measure.getNotEmptyBeats();
		}
		return beats;
	}

	private boolean hasText(String value) {
		return (value != null && value.trim().length() > 0);
	}

	private String nullSafe(String value) {
		return (value != null ? value : "");
	}

	public UIFont getTitleFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.titleFont == null || this.titleFont.isDisposed())) {
			this.titleFont = factory.createFont(this.getResources().getDefaultFont().getName(), (16.0f * this.getFontScale()), true, false);
		}
		return this.titleFont;
	}

	public UIFont getArtistFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.artistFont == null || this.artistFont.isDisposed())) {
			this.artistFont = factory.createFont(this.getResources().getDefaultFont().getName(), (12.0f * this.getFontScale()), true, false);
		}
		return this.artistFont;
	}

	public UIFont getAlbumFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.albumFont == null || this.albumFont.isDisposed())) {
			this.albumFont = factory.createFont(this.getResources().getDefaultFont().getName(), (10.0f * this.getFontScale()), true, false);
		}
		return this.albumFont;
	}

	public UIFont getInfoFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.infoFont == null || this.infoFont.isDisposed())) {
			this.infoFont = factory.createFont(this.getResources().getDefaultFont().getName(), (8.0f * this.getFontScale()), true, false);
		}
		return this.infoFont;
	}

	public UIFont getTemplateFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.templateFont == null || this.templateFont.isDisposed())) {
			this.templateFont = factory.createFont(this.getResources().getDefaultFont().getName(), (8.0f * this.getFontScale()), false, false);
		}
		return this.templateFont;
	}

	public UIFont getHeaderFont(int index) {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory == null) {
			return null;
		}
		PrintAdvancedSettings.HeaderLine line = this.advanced.getHeaderLines().get(index);
		if (this.headerFonts[index] == null || this.headerFonts[index].isDisposed()) {
			String fontName = line.getFont();
			if (!this.hasText(fontName)) {
				fontName = this.getResources().getDefaultFont().getName();
			}
			this.headerFonts[index] = factory.createFont(fontName, (line.getFontSize() * this.getFontScale()), line.isBold(), false);
		}
		return this.headerFonts[index];
	}

	public UIFont getWatermarkFont() {
		UIResourceFactory factory = this.getComponent().getResourceFactory();
		if (factory != null && (this.watermarkFont == null || this.watermarkFont.isDisposed())) {
			this.watermarkFont = factory.createFont(this.getResources().getDefaultFont().getName(), (this.advanced.getWatermarkSize() * this.getFontScale()), true, false);
		}
		return this.watermarkFont;
	}

	public void disposeLayout() {
		super.disposeLayout();

		if (this.titleFont != null && !this.titleFont.isDisposed()) {
			this.titleFont.dispose();
		}
		if (this.artistFont != null && !this.artistFont.isDisposed()) {
			this.artistFont.dispose();
		}
		if (this.albumFont != null && !this.albumFont.isDisposed()) {
			this.albumFont.dispose();
		}
		if (this.infoFont != null && !this.infoFont.isDisposed()) {
			this.infoFont.dispose();
		}
		if (this.templateFont != null && !this.templateFont.isDisposed()) {
			this.templateFont.dispose();
		}
		for (int i = 0; i < this.headerFonts.length; i++) {
			if (this.headerFonts[i] != null && !this.headerFonts[i].isDisposed()) {
				this.headerFonts[i].dispose();
			}
		}
		if (this.watermarkFont != null && !this.watermarkFont.isDisposed()) {
			this.watermarkFont.dispose();
		}
	}

	private class TempLine {

		protected float tempWidth;
		protected int lastIndex = -1;
		protected boolean fullLine;
		protected float maxY = 0;
		protected float minY = 50;
		protected List<Integer> measures;

		public TempLine() {
			this.measures = new ArrayList<Integer>();
		}

		public void addMeasure(int index) {
			this.measures.add(Integer.valueOf(index));
			this.lastIndex = index;
		}
	}
}
