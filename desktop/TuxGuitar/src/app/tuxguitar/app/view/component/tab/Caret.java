/*
 * Created on 30-nov-2005
 *
 */
package app.tuxguitar.app.view.component.tab;

import java.util.Iterator;
import java.util.List;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.document.TGDocument;
import app.tuxguitar.app.document.TGDocumentListManager;
import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.app.util.MidiTickUtil;
import app.tuxguitar.graphics.control.TGBeatImpl;
import app.tuxguitar.graphics.control.TGLayout;
import app.tuxguitar.graphics.control.TGMeasureImpl;
import app.tuxguitar.graphics.control.TGTrackImpl;
import app.tuxguitar.graphics.control.TGTrackSpacing;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.song.managers.TGMeasureManager;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGDuration;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGString;
import app.tuxguitar.song.models.TGVelocities;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.ui.resource.UIColor;
import app.tuxguitar.ui.resource.UIColorModel;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.resource.UIResource;
import app.tuxguitar.util.TGContext;

/**
 * @author julian
 */
public class Caret {

	private Tablature tablature;
	private TGTrackImpl selectedTrack;
	private TGMeasureImpl selectedMeasure;
	private TGBeat selectedBeat;
	private TGVoice selectedVoice;
	private TGNote selectedNote;
	private TGDuration selectedDuration;
	private TGString selectedString;
	private long position;
	private int string;
	private int voice;
	private int velocity;
	private boolean restBeat;
	private boolean changes;

	private UIColor colorCurrentVoice;
	private UIColor colorOtherVoice;
	private int alpha;

	public Caret(Tablature tablature) {
		this.tablature = tablature;
		this.selectedDuration = getSongManager().getFactory().newDuration();
		this.string = 1;
		this.velocity = TGVelocities.DEFAULT;
		this.changes = false;
	}

	public synchronized void update(){
		int trackNumber = (this.selectedTrack != null)?this.selectedTrack.getNumber():1;
		update(trackNumber,this.position,this.string);
	}

	public synchronized void update(int trackNumber){
		update(trackNumber,this.position,this.string);
	}

	public synchronized void update(int trackNumber,long position,int string){
		update(trackNumber, position, string,getVelocity());
	}

	public synchronized void update(int trackNumber, long position, int string, int velocity) {
		TGContext context = this.tablature.getContext();
		MidiPlayer midiPlayer = MidiPlayer.getInstance(context);

		long realPosition = ((midiPlayer.isRunning()) ? MidiTickUtil.getStart(context, midiPlayer.getTickPosition()):position);
		TGTrackImpl track = findTrack(trackNumber);
		TGMeasureImpl measure = null;
		if ((this.selectedMeasure != null) && getSongManager().isFreeEditionMode(this.selectedMeasure) && 
				(this.selectedMeasure.getTrack().getNumber()==this.selectedTrack.getNumber())
				&& (this.selectedMeasure.getNumber()<= track.countMeasures())) {
			measure = this.selectedMeasure;
		}
		else {
			measure = findMeasure(realPosition,track);
		}
		TGBeat beat = findBeat(realPosition,measure);
		if(track != null && measure != null && beat != null){
			moveTo(track, measure, beat,string);
		}
		setVelocity(velocity);
	}

	public void moveTo(TGTrackImpl selectedTrack, TGMeasureImpl selectedMeasure, TGBeat selectedBeat,int string) {
		this.selectedTrack = selectedTrack;
		this.selectedMeasure = selectedMeasure;
		this.selectedBeat = selectedBeat;
		this.string = string;
		this.updatePosition();
		this.updateDuration();
		this.updateString();
		this.updateNote();
		this.updateVoice();
		this.updateBeat();
		this.setChanges(true);
		this.saveState();
	}

	private TGTrackImpl findTrack(int number){
		TGTrackImpl track = (TGTrackImpl)getSongManager().getTrack(getSong(), number);
		if(track == null){
			track = (TGTrackImpl)getSongManager().getFirstTrack(getSong());
		}
		return track;
	}

	private TGMeasureImpl findMeasure(long position,TGTrackImpl track){
		TGMeasureImpl measure = null;
		if(track != null){
			measure = (TGMeasureImpl)getSongManager().getTrackManager().getMeasureAt(track,position);
			if(measure == null){
				measure = (TGMeasureImpl)getSongManager().getTrackManager().getFirstMeasure(track);
			}
		}
		return measure;
	}

	private TGBeat findBeat(long position,TGMeasureImpl measure){
		TGBeat beat = null;
		if(measure != null){
			TGMeasureManager manager = getSongManager().getMeasureManager();
			TGVoice voice = manager.getVoiceIn(measure, position, getVoice());
			if( voice != null ){
				beat = voice.getBeat();
			}
			if (beat == null) {
				beat = manager.getFirstBeat(measure.getBeats());
			}
		}
		return beat;
	}

	public synchronized void goToTickPosition() {
		TGContext context = this.tablature.getContext();
		MidiPlayer midiPlayer = MidiPlayer.getInstance(context);

		long start = MidiTickUtil.getStart(context, midiPlayer.getTickPosition());
		this.update(this.selectedTrack.getNumber(), start, this.string);
		this.setChanges(true);
	}

	public void paintCaret(TGLayout layout, UIPainter painter) {
		if(!TuxGuitar.getInstance().getPlayer().isRunning()){
			if (this.selectedMeasure != null && !this.selectedMeasure.isOutOfBounds() && this.selectedBeat instanceof TGBeatImpl) {
				TGBeatImpl beat = (TGBeatImpl)this.selectedBeat;
				if( (layout.getStyle() & TGLayout.DISPLAY_TABLATURE) != 0){
					boolean expectedVoice = (getSelectedNote() == null || getSelectedNote().getVoice().getIndex() == getVoice());
					float stringSpacing = this.tablature.getViewLayout().getStringSpacing();
					float leftSpacing = beat.getMeasureImpl().getHeaderImpl().getLeftSpacing(layout);
					float width = ((stringSpacing - (3.0f * layout.getScale())) * 2);
					float height = ((stringSpacing - (3.0f * layout.getScale())) * 2);
					float xMargin = ((width / 2.0f) - (2.0f * layout.getScale()));
					float yMargin = (height / 2.0f);
					float x = (this.selectedMeasure.getPosX() + beat.getPosX() + beat.getSpacing(layout) + leftSpacing - xMargin);
					float y = (this.selectedMeasure.getPosY() + this.selectedMeasure.getTs().getPosition(TGTrackSpacing.POSITION_TABLATURE) + ((this.string * stringSpacing) - stringSpacing) - yMargin);
					this.setPaintStyle(painter, expectedVoice);

					painter.setAntialias(false);
					for (int style : new int[] {UIPainter.PATH_FILL, UIPainter.PATH_DRAW}) {
						painter.initPath(style);
						painter.setAlpha(style == UIPainter.PATH_FILL ? this.alpha : 255);
						painter.addRoundedRectangle(x, y, width, height, 2f);
						painter.closePath();
					}
				}
				else if( (layout.getStyle() & TGLayout.DISPLAY_SCORE) != 0){
					float line = this.tablature.getViewLayout().getScoreLineSpacing();
					float leftSpacing = beat.getMeasureImpl().getHeaderImpl().getLeftSpacing(layout);
					float xMargin = (2.0f * layout.getScale());
					float x1 = this.selectedMeasure.getPosX() + beat.getPosX() + beat.getSpacing(layout) + leftSpacing - xMargin;
					float x2 = (x1 + layout.getScoreNoteWidth() + xMargin);
					float y1 = this.selectedMeasure.getPosY() + this.selectedMeasure.getTs().getPosition(TGTrackSpacing.POSITION_TOP) - line;
					float y2 = this.selectedMeasure.getPosY() + this.selectedMeasure.getTs().getPosition(TGTrackSpacing.POSITION_BOTTOM);
					this.setPaintStyle(painter, true);

					painter.initPath();
					painter.moveTo(x1, y1);
					painter.lineTo(x1 + ((x2 - x1) / 2f), y1 + (line / 2f));
					painter.lineTo(x2, y1);
					painter.moveTo(x1, y2 + line);
					painter.lineTo(x1 + ((x2 - x1) / 2f), y2 + (line / 2f));
					painter.lineTo(x2, y2 + line);
					painter.closePath();
				}
			}
		}
	}

	public void setPaintStyle(UIPainter painter, boolean expectedVoice){
		UIColor color = ( expectedVoice ? this.colorCurrentVoice : this.colorOtherVoice );
		if( color != null ){
			painter.setForeground(color);
			painter.setBackground(color);
		}
	}

	public boolean moveRight() {
		if (getSelectedBeat() != null) {
			TGMeasureImpl measure = getMeasure();
			TGVoice voice = getSongManager().getMeasureManager().getNextVoice(measure.getBeats(),getSelectedBeat(), getVoice());
			TGBeat beat = (voice != null ? voice.getBeat() : null );
			if (beat == null){
				//si no habia mas componentes. busco el siguiente compas
				measure = (TGMeasureImpl)getSongManager().getTrackManager().getNextMeasure(getMeasure());
				if (measure == null) {
					return false;
				}
				voice = getSongManager().getMeasureManager().getFirstVoice(measure.getBeats(), getVoice());
				beat = (voice != null ? voice.getBeat() : null );
				if( beat == null ){
					beat = getSongManager().getMeasureManager().getFirstBeat(measure.getBeats());
				}
			}
			if(beat != null){
				moveTo(getTrack(), measure, beat, getStringNumber());
			}
		}
		return true;
	}

	public void moveLeft() {
		if (getSelectedBeat() != null) {
			TGMeasureImpl measure = getMeasure();
			TGVoice voice = getSongManager().getMeasureManager().getPreviousVoice(measure.getBeats(),getSelectedBeat(), getVoice());
			TGBeat beat = (voice != null ? voice.getBeat() : null );
			if (beat == null) {
				//si no habia mas componentes. busco el compas anterior
				measure = (TGMeasureImpl)getSongManager().getTrackManager().getPrevMeasure(getMeasure());
				if (measure == null) {
					return;
				}
				voice = getSongManager().getMeasureManager().getLastVoice(measure.getBeats(), getVoice());
				beat = (voice != null ? voice.getBeat() : null );
				if( beat == null ){
					beat = getSongManager().getMeasureManager().getFirstBeat(measure.getBeats());
				}
			}
			if(beat != null){
				moveTo(getTrack(), measure, beat, getStringNumber());
			}
		}
	}

	public boolean moveLineUp() {
		return this.moveLine(-1);
	}

	public boolean moveLineDown() {
		return this.moveLine(1);
	}

	public boolean movePageUp(float visibleHeight) {
		return this.movePage(-1, visibleHeight);
	}

	public boolean movePageDown(float visibleHeight) {
		return this.movePage(1, visibleHeight);
	}

	private boolean moveLine(int direction) {
		return this.moveVertical(direction, 0f, false);
	}

	private boolean movePage(int direction, float visibleHeight) {
		return this.moveVertical(direction, visibleHeight, true);
	}

	/**
	 * Moves between score lines while preserving the approximate horizontal and
	 * musical position. Measures sharing the same {@code posY} belong to the same
	 * score line. Searching only the selected track prevents a multi-track layout
	 * from redirecting the caret to another track.
	 */
	private boolean moveVertical(int direction, float movementDistance, boolean pageMovement) {
		if (direction == 0 || this.selectedMeasure == null || this.selectedBeat == null
				|| this.selectedTrack == null) {
			return false;
		}

		float currentY = this.selectedMeasure.getPosY();
		Float targetY = null;
		float expectedY = currentY + (direction * movementDistance);
		float bestYDistance = Float.MAX_VALUE;
		boolean targetWithinPage = false;

		/*
		 * For line movement, choose the nearest distinct Y coordinate. For page
		 * movement, prefer the line closest to the page boundary without crossing it.
		 * This keeps one previously visible line as orientation. If no line fits within
		 * the page, use the nearest line beyond the boundary so movement still occurs.
		 */
		Iterator<TGMeasure> measures = this.selectedTrack.getMeasures();
		while (measures.hasNext()) {
			float measureY = ((TGMeasureImpl) measures.next()).getPosY();
			/* Ignore the current line and lines opposite to the requested direction. */
			if ((direction < 0 && measureY < currentY) || (direction > 0 && measureY > currentY)) {
				/* A page candidate is inside the page if it has not crossed expectedY. */
				boolean withinPage = (!pageMovement
						|| (direction < 0 && measureY >= expectedY)
						|| (direction > 0 && measureY <= expectedY));
				float distance = (pageMovement
						? Math.abs(expectedY - measureY)
						: Math.abs(currentY - measureY));
				/* Prefer a line inside the page, then the closest line in that category. */
				if ((withinPage && !targetWithinPage)
						|| (withinPage == targetWithinPage && distance < bestYDistance)) {
					bestYDistance = distance;
					targetY = measureY;
					targetWithinPage = withinPage;
				}
			}
		}
		if (targetY == null) {
			return false;
		}

		/* Preserve the visual column by selecting the measure closest to the current X. */
		float currentMeasureX = this.selectedMeasure.getPosX();
		TGMeasureImpl targetMeasure = null;
		float bestDistance = Float.MAX_VALUE;
		measures = this.selectedTrack.getMeasures();
		while (measures.hasNext()) {
			TGMeasureImpl measure = (TGMeasureImpl) measures.next();
			if (measure.getPosY() == targetY.floatValue()) {
				float distance = Math.abs(currentMeasureX - measure.getPosX());
				if (distance < bestDistance) {
					bestDistance = distance;
					targetMeasure = measure;
				}
			}
		}

		TGBeat targetBeat = this.findCorrespondingBeat(this.selectedMeasure,
				this.selectedBeat, targetMeasure, this.voice);
		if (targetBeat == null) {
			return false;
		}

		this.moveTo(this.selectedTrack, targetMeasure, targetBeat, this.selectedString.getNumber());
		return true;
	}

	private TGBeat findCorrespondingBeat(TGMeasureImpl currentMeasure, TGBeat currentBeat,
			TGMeasureImpl targetMeasure, int selectedVoice) {
		if (targetMeasure == null || targetMeasure.getBeats().isEmpty()) {
			return null;
		}

		/* Mapping the relative position retains the musical column across time signatures. */
		double relativePosition = ((double) (currentBeat.getStart() - currentMeasure.getStart())
				/ Math.max(1L, currentMeasure.getLength()));
		long targetPosition = targetMeasure.getStart()
				+ Math.round(relativePosition * targetMeasure.getLength());
		TGBeat targetBeat = this.findClosestBeat(targetMeasure, targetPosition, selectedVoice, true);
		return (targetBeat != null ? targetBeat
				: this.findClosestBeat(targetMeasure, targetPosition, selectedVoice, false));
	}

	private TGBeat findClosestBeat(TGMeasureImpl measure, long targetPosition, int selectedVoice,
			boolean requireVoiceContent) {
		TGBeat targetBeat = null;
		long bestDistance = Long.MAX_VALUE;
		Iterator<TGBeat> beats = measure.getBeats().iterator();
		while (beats.hasNext()) {
			TGBeat beat = beats.next();
			if (!requireVoiceContent || !beat.getVoice(selectedVoice).isEmpty()) {
				long distance = Math.abs(targetPosition - beat.getStart());
				if (distance < bestDistance) {
					bestDistance = distance;
					targetBeat = beat;
				}
			}
		}
		return targetBeat;
	}

	/**
	 * After moving the caret, select the duration of the current beat.
	 * Exception: in a measure without any note, keep the selected duration (if it fits), so that it does not need
	 * to be selected again in each new measure. This can be disabled in settings
	 */
	private void updateDuration() {
		if (this.selectedBeat != null && !this.isSelectedDurationKept()) {
			this.selectedDuration.copyFrom(this.selectedBeat.getVoice(getVoice()).getDuration());
		}
	}

	private boolean isSelectedDurationKept() {
		return TGConfigManager.getInstance(this.tablature.getContext()).getBooleanValue(TGConfigKeys.KEEP_DURATION_IN_EMPTY_MEASURE)
				&& getSongManager().getMeasureManager().isFreeForDuration(this.selectedBeat, getVoice(), this.selectedDuration);
	}

	public void moveUp() {
		int stringCount = this.selectedTrack.stringCount() ;
		int nextString = (( (this.string - 2 + stringCount) % stringCount) + 1);
		setStringNumber(nextString);
	}

	public void moveDown() {
		int stringCount = this.selectedTrack.stringCount() ;
		int nextString = ( (this.string  % stringCount) + 1);
		setStringNumber(nextString);
	}

	public void setStringNumber(int number){
		this.string = number;
		this.updateNote();
		this.saveState();
	}

	public int getStringNumber(){
		return this.string;
	}

	public long getPosition() {
		return this.position;
	}

	public TGMeasureImpl getMeasure() {
		return this.selectedMeasure;
	}

	public TGTrackImpl getTrack() {
		return this.selectedTrack;
	}

	public TGDuration getDuration() {
		return this.selectedDuration;
	}

	public void setSelectedDuration(TGDuration selectedDuration) {
		this.selectedDuration = selectedDuration;
	}

	public TGString getSelectedString() {
		return this.selectedString;
	}

	private void updatePosition(){
		this.position = getSelectedBeat().getStart();
	}

	private void updateString(){
		if( this.string < 1 || this.string > getTrack().stringCount() ){
			this.string = 1;
		}

		// find selected string
		List<?> strings = getTrack().getStrings();
		Iterator<?> it = strings.iterator();
		while (it.hasNext()) {
			TGString instrumentString = (TGString) it.next();
			if (instrumentString.getNumber() == this.string) {
				this.selectedString = instrumentString;
			}
		}
	}

	public boolean hasChanges() {
		return this.changes;
	}

	public void setChanges(boolean changes) {
		this.changes = changes;
	}

	public int getVelocity() {
		return this.velocity;
	}

	public void setVelocity(int velocity) {
		this.velocity = velocity;
	}

	private void updateNote(){
		this.selectedNote = null;

		TGString string = getSelectedString();
		if( string != null ){
			this.selectedNote = getSongManager().getMeasureManager().getNote(getMeasure(),getPosition(),string.getNumber());
		}
	}

	public TGNote getSelectedNote(){
		return this.selectedNote;
	}

	private void updateBeat(){
		this.restBeat = this.selectedBeat.isRestBeat();
	}

	public TGBeatImpl getSelectedBeat(){
		return (TGBeatImpl)this.selectedBeat;
	}

	public TGSongManager getSongManager(){
		return this.tablature.getSongManager();
	}

	public TGSong getSong(){
		return this.tablature.getSong();
	}

	private void updateVoice(){
		this.selectedVoice = this.getSelectedBeat().getVoice(this.getVoice());
	}

	public TGVoice getSelectedVoice() {
		return this.selectedVoice;
	}

	public int getVoice() {
		return this.voice;
	}

	public void setVoice(int voice) {
		this.voice = voice;
		this.update();
	}

	public boolean isRestBeatSelected(){
		return this.restBeat;
	}

	public void setColorCurrentVoice(UIColorModel cm){
		this.disposeResource( this.colorCurrentVoice );
		this.colorCurrentVoice = this.tablature.getResourceFactory().createColor(cm);
	}

	public void setColorOtherVoice(UIColorModel cm){
		this.disposeResource( this.colorOtherVoice );
		this.colorOtherVoice = this.tablature.getResourceFactory().createColor(cm);
	}

	public void setAlpha(int alpha) {
		this.alpha = alpha;
	}

	private void saveState() {
		TGDocument document = TGDocumentListManager.getInstance(this.tablature.getContext()).findDocument(selectedTrack.getSong());
		document.setCaretBeat(this.getSelectedBeat());
		document.setCaretString(this.getStringNumber());
	}

	public void restoreStateFrom(TGDocument document) {
		TGBeat beat = document.getCaretBeat();
		int stringNb = document.getCaretString();
		if (beat != null && stringNb!=0) {
			TGMeasureImpl measure = (TGMeasureImpl) beat.getMeasure();
			this.moveTo((TGTrackImpl) measure.getTrack(), measure, beat, stringNb);
		} else {
			TGTrackImpl track = findTrack(1);
			this.selectedMeasure = (TGMeasureImpl)track.getMeasure(0);
			update(1, TGDuration.QUARTER_TIME, 1);
		}
	}

	public void disposeResource(UIResource resource){
		if( resource != null && !resource.isDisposed() ){
			resource.dispose();
		}
	}

	public void dispose(){
		this.disposeResource( this.colorCurrentVoice );
		this.disposeResource( this.colorOtherVoice );
	}
}
