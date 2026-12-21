package app.tuxguitar.editor.action.composition;

import java.util.Iterator;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.util.TGContext;

public class TGChangeKeySignatureRangeAction extends TGActionBase {

	public static final String NAME = "action.composition.change-key-signature-range";
	public static final String ATTRIBUTE_FROM = "change-key-signature-range.from";
	public static final String ATTRIBUTE_TO = "change-key-signature-range.to";
	public static final String ATTRIBUTE_ALL_TRACKS = "change-key-signature-range.all-tracks";


	public TGChangeKeySignatureRangeAction(TGContext context) {
		super(context, NAME);
	}

	@Override
	protected void processAction(TGActionContext actionContext) {
		Boolean applyToAllTracks = ((Boolean) actionContext.getAttribute(ATTRIBUTE_ALL_TRACKS));
		int from = ((Integer) actionContext.getAttribute(ATTRIBUTE_FROM)).intValue(); 
		int to = ((Integer) actionContext.getAttribute(ATTRIBUTE_TO)).intValue(); 
		TGTrack track = ((TGTrack) actionContext.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK));

		Iterator<TGTrack> tracks = track.getSong().getTracks();
		while (tracks.hasNext()) {
			TGTrack currentTrack = tracks.next();
			if ((Boolean.TRUE.equals(applyToAllTracks) || (track == currentTrack)) && !currentTrack.isPercussion()) {
				Iterator<TGMeasure> measures = currentTrack.getMeasures();
				while (measures.hasNext()) {
					TGMeasure measure = measures.next();
					if ((measure.getNumber() >= from) && (measure.getNumber() <= to)) {
						actionContext.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE, measure);
						TGActionManager.getInstance(getContext()).execute(TGChangeKeySignatureAction.NAME, actionContext);
					}
				}
			}
		}
	}


}
