package app.tuxguitar.app.action.impl.note;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.view.component.tab.TablatureEditor;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.editor.action.measure.TGAddMeasureAction;
import app.tuxguitar.editor.action.note.TGCopyBeatToMeasureAction;
import app.tuxguitar.song.managers.TGMeasureManager;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.util.TGContext;

/**
 * Copy current beat after the last note of the measure, or in next measure if there is not enough space.
 * Then move caret to next note
 */
public class TGCopyBeatToMeasureEndAction extends TGActionBase {

	public static final String NAME = "action.beat.general.copy-to-measure-end";

	/** beat where the caret shall be moved after the copy, not set if nothing was copied */
	public static final String ATTRIBUTE_NEXT_BEAT = "copyToMeasureEnd-nextBeat";

	public TGCopyBeatToMeasureEndAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context) {
		TGVoice voice = (TGVoice) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_VOICE);
		if (voice == null || voice.isEmpty() || voice.isRestVoice()) {
			return;
		}
		TGActionManager actionManager = TGActionManager.getInstance(getContext());
		TGSongManager songManager = getSongManager(context);
		TGMeasureManager measureManager = songManager.getMeasureManager();
		TGBeat beat = voice.getBeat();

		TGMeasure target = beat.getMeasure();
		if (!measureManager.canCopyVoiceToMeasureEnd(voice, target)) {
			if (voice.getDuration().getPreciseTime() > target.getPreciseLength()) {
				return;
			}
			TGMeasure nextMeasure = songManager.getTrackManager().getNextMeasure(target);
			if (nextMeasure == null) {
				// end of song
				TGSong song = (TGSong) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG);
				context.setAttribute(TGAddMeasureAction.ATTRIBUTE_MEASURE_NUMBER, Integer.valueOf(song.countMeasureHeaders() + 1));
				actionManager.execute(TGAddMeasureAction.NAME, context);
				nextMeasure = songManager.getTrackManager().getNextMeasure(target);
			}
			if (nextMeasure == null || !measureManager.canCopyVoiceToMeasureEnd(voice, nextMeasure)) {
				return;
			}
			target = nextMeasure;
		}

		TablatureEditor.getInstance(getContext()).getTablature().getSelector().clearSelection();
		context.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE, target);
		context.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_HEADER, target.getHeader());
		actionManager.execute(TGCopyBeatToMeasureAction.NAME, context);

		context.setAttribute(ATTRIBUTE_NEXT_BEAT, measureManager.getNextBeatWithNotes(beat, voice.getIndex()));
	}
}
