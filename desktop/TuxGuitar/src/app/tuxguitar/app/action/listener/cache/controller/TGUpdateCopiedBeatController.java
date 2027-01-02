package app.tuxguitar.app.action.listener.cache.controller;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.action.impl.note.TGCopyBeatToMeasureEndAction;
import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.app.view.component.tab.Caret;
import app.tuxguitar.graphics.control.TGMeasureImpl;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.util.TGContext;

public class TGUpdateCopiedBeatController extends TGUpdateItemsController {

	public TGUpdateCopiedBeatController() {
		super();
	}

	@Override
	public void update(final TGContext context, TGActionContext actionContext) {
		final TGBeat nextBeat = (TGBeat) actionContext.getAttribute(TGCopyBeatToMeasureEndAction.ATTRIBUTE_NEXT_BEAT);
		if (nextBeat != null) {
			// move caret after measures update: a new measure may have been added
			this.findUpdateBuffer(context, actionContext).doPostUpdate(new Runnable() {
				public void run() {
					Caret caret = TuxGuitar.getInstance().getTablatureEditor().getTablature().getCaret();
					caret.moveTo(caret.getTrack(), (TGMeasureImpl) nextBeat.getMeasure(), nextBeat, caret.getStringNumber());
					if (TGConfigManager.getInstance(context).getBooleanValue(TGConfigKeys.PLAY_WHEN_MOVING)) {
						TuxGuitar.getInstance().playBeat(nextBeat);
					}
				}
			});
		}
		super.update(context, actionContext);
	}
}
