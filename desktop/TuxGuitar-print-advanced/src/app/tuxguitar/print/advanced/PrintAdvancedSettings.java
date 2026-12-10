package app.tuxguitar.print.advanced;

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.app.document.TGDocument;
import app.tuxguitar.app.document.TGDocumentListManager;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.configuration.TGConfigManager;

/**
 * Persistent settings of the advanced print plugin.
 * Stored in the user config directory as "tuxguitar-print-advanced.cfg".
 */
public class PrintAdvancedSettings {

	public static final String KEY_MARGIN_TOP = "print.margin.top";
	public static final String KEY_MARGIN_BOTTOM = "print.margin.bottom";
	public static final String KEY_MARGIN_LEFT = "print.margin.left";
	public static final String KEY_MARGIN_RIGHT = "print.margin.right";

	/** Legacy header keys (text only, one shared font). Read for migration, no longer written. */
	public static final String KEY_HEADER_LEFT = "print.header.left";
	public static final String KEY_HEADER_CENTER = "print.header.center";
	public static final String KEY_HEADER_RIGHT = "print.header.right";
	public static final String KEY_HEADER_FONT = "print.header.font";
	public static final String KEY_HEADER_FONT_SIZE = "print.header.font.size";
	public static final String KEY_HEADER_FONT_BOLD = "print.header.font.bold";

	public static final String KEY_HEADER_OFFSET_X = "print.header.offset.x";
	public static final String KEY_HEADER_OFFSET_Y = "print.header.offset.y";
	public static final String KEY_HEADER_LINE_SPACING = "print.header.line.spacing";

	public static final String KEY_FOOTER_LEFT = "print.footer.left";
	public static final String KEY_FOOTER_CENTER = "print.footer.center";
	public static final String KEY_FOOTER_RIGHT = "print.footer.right";

	public static final String KEY_TITLE_BLOCK = "print.title.block";
	public static final String KEY_TITLE_TRACK_NAME = "print.title.track.name";
	public static final String KEY_TITLE_TUNING = "print.title.tuning";

	public static final String KEY_PAGE_NUMBER_START = "print.page.number.start";
	public static final String KEY_PAGE_BREAK_PER_TRACK = "print.page.break.per.track";
	public static final String KEY_REPEAT_TITLE = "print.page.repeat.title";
	public static final String KEY_WATERMARK_TEXT = "print.watermark.text";
	public static final String KEY_WATERMARK_OPACITY = "print.watermark.opacity";
	public static final String KEY_WATERMARK_SIZE = "print.watermark.size";

	/**
	 * Key of the song the stored settings belong to. When the user prints a different song,
	 * the settings dialog restarts from the built-in defaults instead of the previous values.
	 */
	public static final String KEY_LAST_SONG = "print.last.song";

	public static final int HEADER_LINE_COUNT = 5;

	public static final int ALIGN_LEFT = 0;
	public static final int ALIGN_CENTER = 1;
	public static final int ALIGN_RIGHT = 2;

	public static final float DEFAULT_MARGIN = 10f;

	private float marginTop = DEFAULT_MARGIN;
	private float marginBottom = DEFAULT_MARGIN;
	private float marginLeft = DEFAULT_MARGIN;
	private float marginRight = DEFAULT_MARGIN;

	private List<HeaderLine> headerLines = new ArrayList<HeaderLine>();
	private float headerOffsetX = 0f;
	private float headerOffsetY = 0f;
	private float headerLineSpacing = 2f;

	private String footerLeft = "";
	private String footerCenter = "%{page} / %{pages}";
	private String footerRight = "";

	private boolean titleBlockEnabled = true;
	private boolean printTrackName = true;
	private boolean printTuning = true;

	private int pageNumberStart = 1;
	private boolean pageBreakPerTrack = true;
	private boolean repeatTitleOnNewPage = false;

	private String watermarkText = "";
	private int watermarkOpacity = 12;
	private float watermarkSize = 40f;

	/** Document these values were loaded from / saved for; null means "not bound to a song". */
	private String songKey = null;

	public PrintAdvancedSettings() {
		super();

		for (int i = 0; i < HEADER_LINE_COUNT; i++) {
			this.headerLines.add(new HeaderLine());
		}
		this.headerLines.get(0).setEnabled(true);
		this.headerLines.get(0).setText("%{title}");
		this.headerLines.get(0).setAlign(ALIGN_CENTER);
		this.headerLines.get(0).setFontSize(14f);
		this.headerLines.get(0).setBold(true);
	}

	public static PrintAdvancedSettings load(TGContext context) {
		TGConfigManager config = new TGConfigManager(context, PrintAdvancedPlugin.MODULE_ID);
		PrintAdvancedSettings settings = new PrintAdvancedSettings();

		settings.setMarginTop(config.getFloatValue(KEY_MARGIN_TOP, DEFAULT_MARGIN));
		settings.setMarginBottom(config.getFloatValue(KEY_MARGIN_BOTTOM, DEFAULT_MARGIN));
		settings.setMarginLeft(config.getFloatValue(KEY_MARGIN_LEFT, DEFAULT_MARGIN));
		settings.setMarginRight(config.getFloatValue(KEY_MARGIN_RIGHT, DEFAULT_MARGIN));

		settings.loadHeaderLines(config);

		settings.setHeaderOffsetX(config.getFloatValue(KEY_HEADER_OFFSET_X, 0f));
		settings.setHeaderOffsetY(config.getFloatValue(KEY_HEADER_OFFSET_Y, 0f));
		settings.setHeaderLineSpacing(config.getFloatValue(KEY_HEADER_LINE_SPACING, 2f));

		settings.setFooterLeft(config.getStringValue(KEY_FOOTER_LEFT, ""));
		settings.setFooterCenter(config.getStringValue(KEY_FOOTER_CENTER, "%{page} / %{pages}"));
		settings.setFooterRight(config.getStringValue(KEY_FOOTER_RIGHT, ""));

		settings.setTitleBlockEnabled(config.getBooleanValue(KEY_TITLE_BLOCK, true));
		settings.setPrintTrackName(config.getBooleanValue(KEY_TITLE_TRACK_NAME, true));
		settings.setPrintTuning(config.getBooleanValue(KEY_TITLE_TUNING, true));

		settings.setPageNumberStart(config.getIntegerValue(KEY_PAGE_NUMBER_START, 1));
		settings.setPageBreakPerTrack(config.getBooleanValue(KEY_PAGE_BREAK_PER_TRACK, true));
		settings.setRepeatTitleOnNewPage(config.getBooleanValue(KEY_REPEAT_TITLE, false));

		settings.setWatermarkText(config.getStringValue(KEY_WATERMARK_TEXT, ""));
		settings.setWatermarkOpacity(config.getIntegerValue(KEY_WATERMARK_OPACITY, 12));
		settings.setWatermarkSize(config.getFloatValue(KEY_WATERMARK_SIZE, 40f));

		settings.setSongKey(config.getStringValue(KEY_LAST_SONG, null));

		return settings;
	}

	/**
	 * Settings for the dialog: the stored values only when they belong to the song that is
	 * currently open, otherwise a fresh default set. This is what makes the dialog stop
	 * carrying the previous score's margins / header / watermark into a new score.
	 */
	public static PrintAdvancedSettings loadForCurrentDocument(TGContext context) {
		String currentKey = getDocumentKey(context);
		TGConfigManager config = new TGConfigManager(context, PrintAdvancedPlugin.MODULE_ID);
		String storedKey = config.getStringValue(KEY_LAST_SONG, null);

		if (currentKey != null && currentKey.equals(storedKey)) {
			return load(context);
		}

		if (Boolean.getBoolean("tuxguitar.print.advanced.debug")) {
			System.out.println("[print-advanced] settings reset to defaults: current='" + currentKey
					+ "' stored='" + storedKey + "'");
		}

		PrintAdvancedSettings defaults = new PrintAdvancedSettings();
		defaults.setSongKey(currentKey);
		return defaults;
	}

	/** Identity of the document in the editor: its file, or the song object for unsaved documents. */
	public static String getDocumentKey(TGContext context) {
		try {
			TGDocumentListManager documentListManager = TGDocumentListManager.getInstance(context);
			if (documentListManager != null) {
				TGDocument document = documentListManager.findCurrentDocument();
				if (document != null && document.getUri() != null && document.getUri().toString().trim().length() > 0) {
					return "uri:" + document.getUri().toString();
				}
			}
		} catch (Throwable throwable) {
			// document list is not available in every UI toolkit, fall through to the song name
		}

		TGSong song = null;
		try {
			song = TGDocumentManager.getInstance(context).getSong();
		} catch (Throwable throwable) {
			song = null;
		}
		if (song == null) {
			return null;
		}
		// unsaved documents have no uri: distinguish them by object identity so a brand new
		// score does not inherit the settings of the previous untitled one
		return "song:" + nullSafe(song.getName()) + "#" + Integer.toHexString(System.identityHashCode(song));
	}

	private void loadHeaderLines(TGConfigManager config) {
		boolean found = false;
		for (int i = 0; i < HEADER_LINE_COUNT; i++) {
			String prefix = getHeaderLineKey(i);
			String text = config.getStringValue(prefix + ".text", null);
			if (text != null) {
				found = true;
				HeaderLine line = this.headerLines.get(i);
				line.setEnabled(config.getBooleanValue(prefix + ".enabled", true));
				line.setText(text);
				line.setAlign(config.getIntegerValue(prefix + ".align", ALIGN_LEFT));
				line.setFont(config.getStringValue(prefix + ".font", ""));
				line.setFontSize(config.getFloatValue(prefix + ".font.size", 8f));
				line.setBold(config.getBooleanValue(prefix + ".font.bold", false));
			}
		}

		if (!found) {
			// migrate the legacy "header left / center / right + one shared font" layout
			String font = config.getStringValue(KEY_HEADER_FONT, "");
			float fontSize = config.getFloatValue(KEY_HEADER_FONT_SIZE, 8f);
			boolean bold = config.getBooleanValue(KEY_HEADER_FONT_BOLD, false);

			this.applyLegacyLine(0, config.getStringValue(KEY_HEADER_CENTER, ""), ALIGN_CENTER, font, fontSize, bold);
			this.applyLegacyLine(1, config.getStringValue(KEY_HEADER_LEFT, ""), ALIGN_LEFT, font, fontSize, bold);
			this.applyLegacyLine(2, config.getStringValue(KEY_HEADER_RIGHT, ""), ALIGN_RIGHT, font, fontSize, bold);
		}
	}

	private void applyLegacyLine(int index, String text, int align, String font, float fontSize, boolean bold) {
		if (text == null || text.trim().length() == 0) {
			return;
		}
		HeaderLine line = this.headerLines.get(index);
		line.setEnabled(true);
		line.setText(text);
		line.setAlign(align);
		line.setFont(font);
		line.setFontSize(fontSize);
		line.setBold(bold);
	}

	public void save(TGContext context) {
		TGConfigManager config = new TGConfigManager(context, PrintAdvancedPlugin.MODULE_ID);

		config.setValue(KEY_MARGIN_TOP, this.marginTop);
		config.setValue(KEY_MARGIN_BOTTOM, this.marginBottom);
		config.setValue(KEY_MARGIN_LEFT, this.marginLeft);
		config.setValue(KEY_MARGIN_RIGHT, this.marginRight);

		for (int i = 0; i < HEADER_LINE_COUNT; i++) {
			String prefix = getHeaderLineKey(i);
			HeaderLine line = this.headerLines.get(i);
			config.setValue(prefix + ".enabled", line.isEnabled());
			config.setValue(prefix + ".text", nullSafe(line.getText()));
			config.setValue(prefix + ".align", line.getAlign());
			config.setValue(prefix + ".font", nullSafe(line.getFont()));
			config.setValue(prefix + ".font.size", line.getFontSize());
			config.setValue(prefix + ".font.bold", line.isBold());
		}

		config.setValue(KEY_HEADER_OFFSET_X, this.headerOffsetX);
		config.setValue(KEY_HEADER_OFFSET_Y, this.headerOffsetY);
		config.setValue(KEY_HEADER_LINE_SPACING, this.headerLineSpacing);

		config.setValue(KEY_FOOTER_LEFT, nullSafe(this.footerLeft));
		config.setValue(KEY_FOOTER_CENTER, nullSafe(this.footerCenter));
		config.setValue(KEY_FOOTER_RIGHT, nullSafe(this.footerRight));

		config.setValue(KEY_TITLE_BLOCK, this.titleBlockEnabled);
		config.setValue(KEY_TITLE_TRACK_NAME, this.printTrackName);
		config.setValue(KEY_TITLE_TUNING, this.printTuning);

		config.setValue(KEY_PAGE_NUMBER_START, this.pageNumberStart);
		config.setValue(KEY_PAGE_BREAK_PER_TRACK, this.pageBreakPerTrack);
		config.setValue(KEY_REPEAT_TITLE, this.repeatTitleOnNewPage);

		config.setValue(KEY_WATERMARK_TEXT, nullSafe(this.watermarkText));
		config.setValue(KEY_WATERMARK_OPACITY, this.watermarkOpacity);
		config.setValue(KEY_WATERMARK_SIZE, this.watermarkSize);

		String key = (this.songKey != null ? this.songKey : getDocumentKey(context));
		if (key != null) {
			this.songKey = key;
			config.setValue(KEY_LAST_SONG, key);
		}

		config.save();
	}

	public String getSongKey() {
		return this.songKey;
	}

	public void setSongKey(String songKey) {
		this.songKey = songKey;
	}

	public static String getHeaderLineKey(int index) {
		return ("print.header.line." + (index + 1));
	}

	private static String nullSafe(String value) {
		return (value != null ? value : "");
	}

	public boolean hasHeader() {
		for (HeaderLine line : this.headerLines) {
			if (line.isPrintable()) {
				return true;
			}
		}
		return false;
	}

	public boolean hasFooter() {
		return (hasText(this.footerLeft) || hasText(this.footerCenter) || hasText(this.footerRight));
	}

	public boolean hasWatermark() {
		return hasText(this.watermarkText);
	}

	private static boolean hasText(String value) {
		return (value != null && value.trim().length() > 0);
	}

	public List<HeaderLine> getHeaderLines() {
		return this.headerLines;
	}

	public float getHeaderOffsetX() {
		return this.headerOffsetX;
	}

	public void setHeaderOffsetX(float headerOffsetX) {
		this.headerOffsetX = headerOffsetX;
	}

	public float getHeaderOffsetY() {
		return this.headerOffsetY;
	}

	public void setHeaderOffsetY(float headerOffsetY) {
		this.headerOffsetY = headerOffsetY;
	}

	public float getHeaderLineSpacing() {
		return this.headerLineSpacing;
	}

	public void setHeaderLineSpacing(float headerLineSpacing) {
		this.headerLineSpacing = headerLineSpacing;
	}

	public float getMarginTop() {
		return this.marginTop;
	}

	public void setMarginTop(float marginTop) {
		this.marginTop = marginTop;
	}

	public float getMarginBottom() {
		return this.marginBottom;
	}

	public void setMarginBottom(float marginBottom) {
		this.marginBottom = marginBottom;
	}

	public float getMarginLeft() {
		return this.marginLeft;
	}

	public void setMarginLeft(float marginLeft) {
		this.marginLeft = marginLeft;
	}

	public float getMarginRight() {
		return this.marginRight;
	}

	public void setMarginRight(float marginRight) {
		this.marginRight = marginRight;
	}

	public String getFooterLeft() {
		return this.footerLeft;
	}

	public void setFooterLeft(String footerLeft) {
		this.footerLeft = footerLeft;
	}

	public String getFooterCenter() {
		return this.footerCenter;
	}

	public void setFooterCenter(String footerCenter) {
		this.footerCenter = footerCenter;
	}

	public String getFooterRight() {
		return this.footerRight;
	}

	public void setFooterRight(String footerRight) {
		this.footerRight = footerRight;
	}

	public boolean isTitleBlockEnabled() {
		return this.titleBlockEnabled;
	}

	public void setTitleBlockEnabled(boolean titleBlockEnabled) {
		this.titleBlockEnabled = titleBlockEnabled;
	}

	public boolean isPrintTrackName() {
		return this.printTrackName;
	}

	public void setPrintTrackName(boolean printTrackName) {
		this.printTrackName = printTrackName;
	}

	public boolean isPrintTuning() {
		return this.printTuning;
	}

	public void setPrintTuning(boolean printTuning) {
		this.printTuning = printTuning;
	}

	public int getPageNumberStart() {
		return this.pageNumberStart;
	}

	public void setPageNumberStart(int pageNumberStart) {
		this.pageNumberStart = pageNumberStart;
	}

	public boolean isPageBreakPerTrack() {
		return this.pageBreakPerTrack;
	}

	public void setPageBreakPerTrack(boolean pageBreakPerTrack) {
		this.pageBreakPerTrack = pageBreakPerTrack;
	}

	public boolean isRepeatTitleOnNewPage() {
		return this.repeatTitleOnNewPage;
	}

	public void setRepeatTitleOnNewPage(boolean repeatTitleOnNewPage) {
		this.repeatTitleOnNewPage = repeatTitleOnNewPage;
	}

	public String getWatermarkText() {
		return this.watermarkText;
	}

	public void setWatermarkText(String watermarkText) {
		this.watermarkText = watermarkText;
	}

	public int getWatermarkOpacity() {
		return this.watermarkOpacity;
	}

	public void setWatermarkOpacity(int watermarkOpacity) {
		this.watermarkOpacity = watermarkOpacity;
	}

	public float getWatermarkSize() {
		return this.watermarkSize;
	}

	public void setWatermarkSize(float watermarkSize) {
		this.watermarkSize = watermarkSize;
	}

	/** One configurable page header line: own text, alignment, font, size and weight. */
	public static class HeaderLine {

		private boolean enabled = false;
		private String text = "";
		private int align = ALIGN_LEFT;
		private String font = "";
		private float fontSize = 8f;
		private boolean bold = false;

		public HeaderLine() {
			super();
		}

		public boolean isPrintable() {
			return (this.enabled && hasText(this.text));
		}

		public boolean isEnabled() {
			return this.enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public String getText() {
			return this.text;
		}

		public void setText(String text) {
			this.text = (text != null ? text : "");
		}

		public int getAlign() {
			return this.align;
		}

		public void setAlign(int align) {
			this.align = align;
		}

		public String getFont() {
			return this.font;
		}

		public void setFont(String font) {
			this.font = (font != null ? font : "");
		}

		public float getFontSize() {
			return this.fontSize;
		}

		public void setFontSize(float fontSize) {
			this.fontSize = fontSize;
		}

		public boolean isBold() {
			return this.bold;
		}

		public void setBold(boolean bold) {
			this.bold = bold;
		}
	}
}
