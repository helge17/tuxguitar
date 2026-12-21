package app.tuxguitar.editor.undo.impl.custom;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.composition.TGChangeKeySignatureAction;
import app.tuxguitar.editor.undo.TGCannotRedoException;
import app.tuxguitar.editor.undo.TGCannotUndoException;
import app.tuxguitar.editor.undo.impl.TGUndoableEditBase;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.util.TGContext;

public class TGUndoableKeySignature extends TGUndoableEditBase{

	private int doAction;
	private long position;
	private int redoableKeySignature;
	private int undoableKeySignature;
	private TGTrack track;

	private TGUndoableKeySignature(TGContext context){
		super(context);
	}

	public void redo(TGActionContext actionContext) throws TGCannotRedoException {
		if(!canRedo()){
			throw new TGCannotRedoException();
		}
		this.changeKeySignature(actionContext, this.getMeasureAt(this.track, this.position), this.redoableKeySignature);
		this.doAction = UNDO_ACTION;
	}

	public void undo(TGActionContext actionContext) throws TGCannotUndoException {
		if(!canUndo()){
			throw new TGCannotUndoException();
		}
		this.changeKeySignature(actionContext, this.getMeasureAt(this.track, this.position), this.undoableKeySignature);
		this.doAction = REDO_ACTION;
	}

	public boolean canRedo() {
		return (this.doAction == REDO_ACTION);
	}

	public boolean canUndo() {
		return (this.doAction == UNDO_ACTION);
	}

	public static TGUndoableKeySignature startUndo(TGContext context, TGMeasure measure) {
		TGUndoableKeySignature undoable = new TGUndoableKeySignature(context);
		undoable.doAction = UNDO_ACTION;
		undoable.position = measure.getStart();
		undoable.undoableKeySignature = measure.getKeySignature();
		undoable.track = measure.getTrack();

		return undoable;
	}

	public TGUndoableKeySignature endUndo(int keySignature){
		this.redoableKeySignature = keySignature;
		return this;
	}

	public TGMeasure getMeasureAt(TGTrack track, Long start) {
		return getSongManager().getTrackManager().getMeasureAt(track, start);
	}

	public void changeKeySignature(TGActionContext context, TGMeasure measure, Integer keySignature) {
		TGActionProcessor tgActionProcessor = this.createByPassUndoableAction(TGChangeKeySignatureAction.NAME);
		tgActionProcessor.setAttribute(TGChangeKeySignatureAction.ATTRIBUTE_KEY_SIGNATURE, keySignature);
		tgActionProcessor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE, measure);
		this.processByPassUndoableAction(tgActionProcessor, context);
	}

}
