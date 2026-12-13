package app.tuxguitar.app.util;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UIFocusEvent;
import app.tuxguitar.ui.event.UIFocusLostListener;
import app.tuxguitar.ui.event.UISelectionEvent;
import app.tuxguitar.ui.event.UISelectionListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIButton;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UILegendPanel;
import app.tuxguitar.ui.widget.UISpinner;
import app.tuxguitar.ui.widget.UIWindow;

// panel with "measures: from/to", to be re-used in dialogs
// implements consistency check between "from" and "to" fields

public class TGMeasureRangePanel {

	private UILegendPanel panel;
	private UISpinner fromSpinner;
	private UISpinner toSpinner;
	private UIButton firstMeasureButton;
	private UIButton lastMeasureButton;
	private int nbMeasures;
	private TGMeasureRangeDialogUpdater updater;
	private UIButton buttonOK;

	public TGMeasureRangePanel(UIWindow parent, UIFactory uiFactory, int nbMeasures, int from, int to,
			UIButton buttonOK) {
		this(parent, uiFactory, nbMeasures, from, to, null, buttonOK);
	}
	public TGMeasureRangePanel(UIWindow parent, UIFactory uiFactory, int nbMeasures, int from, int to,
			TGMeasureRangeDialogUpdater updater) {
		this(parent, uiFactory, nbMeasures, from, to, updater, null);
	}

	private TGMeasureRangePanel(UIWindow parent, UIFactory uiFactory, int nbMeasures, int from, int to,
			TGMeasureRangeDialogUpdater updater, UIButton buttonOK) {
		this.updater = updater;
		this.buttonOK = buttonOK;
		this.nbMeasures = nbMeasures;

		UITableLayout rangeLayout = new UITableLayout();
		this.panel = uiFactory.createLegendPanel(parent);
		panel.setLayout(rangeLayout);

		UILabel fromLabel = uiFactory.createLabel(panel);
		fromLabel.setText(TuxGuitar.getProperty("edit.from") + ":");
		rangeLayout.set(fromLabel, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		// ---- spinners
		this.fromSpinner = uiFactory.createSpinner(panel);
		this.fromSpinner.setMinimum(1);
		this.fromSpinner.setMaximum(nbMeasures);
		this.fromSpinner.setValue(from);
		rangeLayout.set(this.fromSpinner, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1,
				110f, null, null);
		this.fromSpinner.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				TGMeasureRangePanel.this.update();
			}
		});
		this.fromSpinner.addFocusLostListener(new UIFocusLostListener() {
			@Override
			public void onFocusLost(UIFocusEvent event) {
				TGMeasureRangePanel.this.update(TGMeasureRangePanel.this.fromSpinner);
			}
		});

		UILabel toLabel = uiFactory.createLabel(panel);
		toLabel.setText(TuxGuitar.getProperty("edit.to") + ":");
		rangeLayout.set(toLabel, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		this.toSpinner = uiFactory.createSpinner(panel);
		this.toSpinner.setMinimum(1);
		this.toSpinner.setMaximum(nbMeasures);
		this.toSpinner.setValue(to);
		rangeLayout.set(this.toSpinner, 2, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1,
				110f, null, null);
		this.toSpinner.addSelectionListener(new UISelectionListener() {
			@Override
			public void onSelect(UISelectionEvent event) {
				TGMeasureRangePanel.this.update();
			}
		});
		this.toSpinner.addFocusLostListener(new UIFocusLostListener() {
			@Override
			public void onFocusLost(UIFocusEvent event) {
				TGMeasureRangePanel.this.update(TGMeasureRangePanel.this.toSpinner);
			}
		});

		// ---- buttons
		this.firstMeasureButton = uiFactory.createButton(panel);
		this.firstMeasureButton.setText(TuxGuitar.getProperty("measure.first"));
		rangeLayout.set(this.firstMeasureButton, 1, 3, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);
		this.firstMeasureButton.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				TGMeasureRangePanel.this.fromSpinner.setValue(1);
				TGMeasureRangePanel.this.update();
			}
		});
		this.lastMeasureButton = uiFactory.createButton(panel);
		this.lastMeasureButton.setText(TuxGuitar.getProperty("measure.last"));
		rangeLayout.set(this.lastMeasureButton, 2, 3, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);
		this.lastMeasureButton.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				TGMeasureRangePanel.this.toSpinner.setValue(nbMeasures);
				TGMeasureRangePanel.this.update();
			}
		});
		this.update();
		this.fromSpinner.setFocus();
	}

	public UILegendPanel getPanel() {
		return this.panel;
	}

	public int getFrom() {
		return this.fromSpinner.getValue();
	}

	public int getTo() {
		return this.toSpinner.getValue();
	}

	private void update() {
		this.firstMeasureButton.setEnabled(getFrom() != 1);
		this.lastMeasureButton.setEnabled(getTo() != nbMeasures);
		if (this.updater != null) {
			this.updater.update(getFrom(), getTo());
		}
		if (this.buttonOK != null) {
			this.buttonOK.setEnabled(getFrom() <= getTo());
		}
	}

	private void update(UISpinner lostFocusSpinner) {
		UISpinner otherSpinner = (lostFocusSpinner == this.fromSpinner ? this.toSpinner : this.fromSpinner);
		boolean updated = false;

		int clampedValue = (lostFocusSpinner.getValue() < 1 ? 1 : lostFocusSpinner.getValue());
		clampedValue = (clampedValue > this.nbMeasures ? nbMeasures : clampedValue);
		if (clampedValue != lostFocusSpinner.getValue()) {
			lostFocusSpinner.setIgnoreEvents(true);
			lostFocusSpinner.setValue(clampedValue);
			lostFocusSpinner.setIgnoreEvents(false);
			updated = true;
		}

		if (getFrom() > getTo()) {
			otherSpinner.setIgnoreEvents(true);
			otherSpinner.setValue(clampedValue);
			otherSpinner.setIgnoreEvents(false);
			updated = true;
		}

		if (updated) {
			this.update();
		}
	}

	public void setEnabled(boolean enabled) {
		this.fromSpinner.setEnabled(enabled);
		this.firstMeasureButton.setEnabled(enabled);
		this.toSpinner.setEnabled(enabled);
		this.lastMeasureButton.setEnabled(enabled);
	}
}
