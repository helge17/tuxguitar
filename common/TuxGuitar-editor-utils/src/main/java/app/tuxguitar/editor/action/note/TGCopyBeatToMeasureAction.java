package app.tuxguitar.editor.action.note;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.util.TGContext;

/**
 * Copy the notes of ATTRIBUTE_VOICE after the last note of ATTRIBUTE_MEASURE, which may be another measure
 */
public class TGCopyBeatToMeasureAction extends TGActionBase {

	public static final String NAME = "action.beat.general.copy-to-measure";

	public TGCopyBeatToMeasureAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context){
		TGVoice voice = (TGVoice) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_VOICE);
		TGMeasure measure = (TGMeasure) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE);
		getSongManager(context).getMeasureManager().copyVoiceToMeasureEnd(voice, measure);
	}
}
