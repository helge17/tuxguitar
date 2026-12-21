package app.tuxguitar.app.view.dialog.keysignature;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.util.TGMeasureRangeDialogUpdater;
import app.tuxguitar.app.util.TGMeasureRangePanel;
import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.util.TGDialogUtil;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.composition.TGChangeKeySignatureAction;
import app.tuxguitar.editor.action.composition.TGChangeKeySignatureRangeAction;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UISelectionEvent;
import app.tuxguitar.ui.event.UISelectionListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIButton;
import app.tuxguitar.ui.widget.UICheckBox;
import app.tuxguitar.ui.widget.UIDropDownSelect;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UILegendPanel;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.ui.widget.UIRadioButton;
import app.tuxguitar.ui.widget.UISelectItem;
import app.tuxguitar.ui.widget.UIWindow;
import app.tuxguitar.util.TGBeatRange;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGMusicKeyUtils;

public class TGKeySignatureDialog implements TGMeasureRangeDialogUpdater {

	private UIDropDownSelect<Integer> keySignatures;
	private UIDropDownSelect<Integer> majorScales;
	private UIDropDownSelect<Integer> minorScales;
	private TGMeasureRangePanel measureRange;
	private UIButton buttonApply;
	private UIButton buttonOK;
	private UIRadioButton applyToRange;
	private UICheckBox allTracks;
	private int nbMeasures;
	private TGMeasure measure;

	public void show(final TGViewContext context) {
		final TGSong song = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG);
		this.nbMeasures = song.countMeasureHeaders();
		final TGTrack track = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK);
		this.measure = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE);
		final TGBeatRange beatRange = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT_RANGE);
		final Boolean isSelectionActive = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SELECTION_IS_ACTIVE);

		final UIFactory uiFactory = TGApplication.getInstance(context.getContext()).getFactory();
		final UIWindow uiParent = context.getAttribute(TGViewContext.ATTRIBUTE_PARENT);
		final UITableLayout dialogLayout = new UITableLayout();
		final UIWindow dialog = uiFactory.createWindow(uiParent, true, false);

		dialog.setLayout(dialogLayout);
		dialog.setText(TuxGuitar.getProperty("composition.keysignature"));

		//-------key Signature drop down lists-------------------------------------
		UITableLayout keySignatureLayout = new UITableLayout();
		UILegendPanel keySignature = uiFactory.createLegendPanel(dialog);
		keySignature.setLayout(keySignatureLayout);
		keySignature.setText(TuxGuitar.getProperty("composition.keysignature"));
		dialogLayout.set(keySignature, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		UILabel keySignatureLabel = uiFactory.createLabel(keySignature);
		keySignatureLabel.setText(TuxGuitar.getProperty("composition.keysignature") + ":");
		keySignatureLayout.set(keySignatureLabel, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		this.keySignatures = uiFactory.createDropDownSelect(keySignature);

		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.natural"), 0));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-1"), 1));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-2"), 2));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-3"), 3));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-4"), 4));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-5"), 5));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-6"), 6));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.sharp-7"), 7));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-1"), 8));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-2"), 9));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-3"), 10));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-4"), 11));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-5"), 12));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-6"), 13));
		this.keySignatures.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("composition.keysignature.flat-7"), 14));
		this.keySignatures.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				updateLists(keySignatures.getSelectedValue());
			}
		});
		this.keySignatures.setSelectedValue(this.measure.getKeySignature());
		keySignatureLayout.set(this.keySignatures, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 150f, null, null);

		this.majorScales = uiFactory.createDropDownSelect(keySignature);
		this.majorScales.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				updateLists(majorScales.getSelectedValue());
			}
		});
		keySignatureLayout.set(majorScales, 2, 2, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_FILL, true, true, 1, 1, 150f, null, null);
		this.minorScales = uiFactory.createDropDownSelect(keySignature);
		this.minorScales.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				updateLists(minorScales.getSelectedValue());
			}
		});
		keySignatureLayout.set(minorScales, 3, 2, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_FILL, true, true, 1, 1, 150f, null, null);
		for (int ks=0; ks <= 14; ks++) {
			this.majorScales.addItem(new UISelectItem<Integer>(TGMusicKeyUtils.getMajorScaleName(ks) + " " + TuxGuitar.getProperty("scale.major"), ks));
			this.minorScales.addItem(new UISelectItem<Integer>(TGMusicKeyUtils.getMinorScaleName(ks) + " " + TuxGuitar.getProperty("scale.minor"), ks));
		}

		this.updateLists(this.keySignatures.getSelectedValue());

		//--------------------Option Checkboxes-------------------------------
		UITableLayout checkLayout = new UITableLayout();
		UILegendPanel check = uiFactory.createLegendPanel(dialog);
		check.setLayout(checkLayout);
		check.setText(TuxGuitar.getProperty("options"));
		dialogLayout.set(check, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		final UIRadioButton applyToEnd = uiFactory.createRadioButton(check);
		applyToEnd.setText(TuxGuitar.getProperty("composition.keysignature.to-the-end"));
		applyToEnd.setSelected(true);
		applyToEnd.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				TGKeySignatureDialog.this.measureRange.setEnabled(false);
			}
		});
		checkLayout.set(applyToEnd, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		this.applyToRange = uiFactory.createRadioButton(check);
		this.applyToRange.setText(TuxGuitar.getProperty("composition.keysignature.apply-to-range"));
		this.applyToRange.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				TGKeySignatureDialog.this.measureRange.setEnabled(true);
			}
		});
		checkLayout.set(this.applyToRange, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		this.allTracks = uiFactory.createCheckBox(check);
		this.allTracks.setText(TuxGuitar.getProperty("composition.keysignature.apply-to-all-tracks"));
		checkLayout.set(this.allTracks, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		//------------------Measure range--------------------------
		// need to create buttons before updater is set
		UIPanel buttons = uiFactory.createPanel(dialog, false);
		buttonOK = uiFactory.createButton(buttons);
		buttonApply = uiFactory.createButton(buttons);
		int from;
		int to;
		if (isSelectionActive && (beatRange != null) && !beatRange.isEmpty()) {
			from = beatRange.firstMeasure().getNumber();
			to = beatRange.lastMeasure().getNumber();
			applyToEnd.setSelected(false);
			this.applyToRange.setSelected(true);
		} else {
			from = measure.getNumber();
			to = track.countMeasures();
			applyToEnd.setSelected(true);
			applyToRange.setSelected(false);
		}
		this.measureRange = new TGMeasureRangePanel(dialog, uiFactory, this.nbMeasures, from, to, this);
		UILegendPanel rangePanel = this.measureRange.getPanel();
		rangePanel.setText(TuxGuitar.getProperty("composition.keysignature.measure-range"));
		this.measureRange.setEnabled(applyToRange.isSelected());
		dialogLayout.set(rangePanel, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		//------------------BUTTONS--------------------------
		UITableLayout buttonsLayout = new UITableLayout(0f);
		buttons.setLayout(buttonsLayout);
		dialogLayout.set(buttons, 4, 1, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, true, true);

		buttonApply.setText(TuxGuitar.getProperty("apply"));
		buttonApply.setDefaultButton();
		buttonApply.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				changeKeySignature(context.getContext(), track);
			}
		});
		buttonsLayout.set(buttonApply, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);

		buttonOK.setText(TuxGuitar.getProperty("ok"));
		buttonOK.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				changeKeySignature(context.getContext(), track);
				dialog.dispose();
			}
		});
		buttonsLayout.set(buttonOK, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);

		UIButton buttonCancel = uiFactory.createButton(buttons);
		buttonCancel.setText(TuxGuitar.getProperty("cancel"));
		buttonCancel.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				dialog.dispose();
			}
		});
		buttonsLayout.set(buttonCancel, 1, 3, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);
		buttonsLayout.set(buttonCancel, UITableLayout.MARGIN_RIGHT, 0f);

		TGDialogUtil.openDialog(dialog,TGDialogUtil.OPEN_STYLE_CENTER | TGDialogUtil.OPEN_STYLE_PACK);
	}

	private void updateLists(int ks) {
		this.keySignatures.setIgnoreEvents(true);
		this.majorScales.setIgnoreEvents(true);
		this.minorScales.setIgnoreEvents(true);
		this.keySignatures.setSelectedValue(ks);
		this.majorScales.setSelectedValue(ks);
		this.minorScales.setSelectedValue(ks);
		this.keySignatures.setIgnoreEvents(false);
		this.majorScales.setIgnoreEvents(false);
		this.minorScales.setIgnoreEvents(false);
	}

	public void changeKeySignature(TGContext context, TGTrack track) {
		TGActionProcessor tgActionProcessor = new TGActionProcessor(context, TGChangeKeySignatureRangeAction.NAME);
		tgActionProcessor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK, track);
		tgActionProcessor.setAttribute(TGChangeKeySignatureAction.ATTRIBUTE_KEY_SIGNATURE, this.keySignatures.getSelectedValue());
		int fromMeasure;
		int toMeasure;
		if (this.applyToRange.isSelected()) {
			fromMeasure = this.measureRange.getFrom();
			toMeasure = this.measureRange.getTo();
		} else {
			fromMeasure = this.measure.getNumber();
			toMeasure = this.nbMeasures;
		}
		tgActionProcessor.setAttribute(TGChangeKeySignatureRangeAction.ATTRIBUTE_FROM, fromMeasure);
		tgActionProcessor.setAttribute(TGChangeKeySignatureRangeAction.ATTRIBUTE_TO, toMeasure);
		tgActionProcessor.setAttribute(TGChangeKeySignatureRangeAction.ATTRIBUTE_ALL_TRACKS, this.allTracks.isSelected());
		tgActionProcessor.processOnNewThread();
	}

	@Override
	public void update(int from, int to) {
		this.buttonApply.setEnabled(from <= to);
		this.buttonOK.setEnabled(from <= to);
	}
}
