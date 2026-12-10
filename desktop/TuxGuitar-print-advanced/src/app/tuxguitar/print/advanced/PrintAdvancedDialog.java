package app.tuxguitar.print.advanced;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.util.TGDialogUtil;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.graphics.control.TGLayout;
import app.tuxguitar.graphics.control.print.TGPrintSettings;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UISelectionEvent;
import app.tuxguitar.ui.event.UISelectionListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIButton;
import app.tuxguitar.ui.widget.UICheckBox;
import app.tuxguitar.ui.widget.UIDropDownSelect;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UILegendPanel;
import app.tuxguitar.ui.widget.UIContainer;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.ui.widget.UISelectItem;
import app.tuxguitar.ui.widget.UISpinner;
import app.tuxguitar.ui.widget.UITextField;
import app.tuxguitar.ui.widget.UIWindow;

/**
 * Settings dialog of the advanced print plugin: the stock TuxGuitar print options
 * plus margins, page header / footer templates, page numbering and watermark.
 */
public class PrintAdvancedDialog {

	private static final int MIN_ZOOM_VALUE = 50;
	private static final int MAX_ZOOM_VALUE = 200;
	private static final int MAX_MARGIN_VALUE = 120;

	public void show(final TGViewContext context, final PrintAdvancedHandler handler) {
		final TGSong song = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG);
		final PrintAdvancedSettings advanced = PrintAdvancedSettings.loadForCurrentDocument(context.getContext());

		final UIFactory uiFactory = TGApplication.getInstance(context.getContext()).getFactory();
		final UIWindow uiParent = context.getAttribute(TGViewContext.ATTRIBUTE_PARENT);
		final UITableLayout dialogLayout = new UITableLayout();
		final UIWindow dialog = uiFactory.createWindow(uiParent, true, false);

		dialog.setLayout(dialogLayout);
		dialog.setText(TuxGuitar.getProperty("print.advanced.title"));

		//------------------TRACK SELECTION------------------
		UITableLayout trackLayout = new UITableLayout();
		UILegendPanel track = uiFactory.createLegendPanel(dialog);
		track.setLayout(trackLayout);
		track.setText(TuxGuitar.getProperty("track"));
		dialogLayout.set(track, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2, 420f, null, null);

		final UILabel trackLabel = uiFactory.createLabel(track);
		trackLabel.setText(TuxGuitar.getProperty("track") + ":");
		trackLayout.set(trackLabel, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		final UIDropDownSelect<Integer> trackCombo = uiFactory.createDropDownSelect(track);
		for (int number = 1; number <= song.countTracks(); number++) {
			trackCombo.addItem(new UISelectItem<Integer>(TuxGuitar.getInstance().getSongManager().getTrack(song, number).getName(), Integer.valueOf(number)));
		}
		trackCombo.setSelectedValue(Integer.valueOf(TuxGuitar.getInstance().getTablatureEditor().getTablature().getCaret().getTrack().getNumber()));
		trackLayout.set(trackCombo, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		final UICheckBox trackAllCheck = uiFactory.createCheckBox(track);
		trackAllCheck.setText(TuxGuitar.getProperty("edit.all-tracks"));
		trackAllCheck.setSelected(false);
		trackAllCheck.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				trackLabel.setEnabled(!trackAllCheck.isSelected());
				trackCombo.setEnabled(!trackAllCheck.isSelected());
			}
		});
		trackLayout.set(trackAllCheck, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, false, 1, 2);

		//------------------MEASURE RANGE + ZOOM------------------
		UITableLayout rangeLayout = new UITableLayout();
		UILegendPanel range = uiFactory.createLegendPanel(dialog);
		range.setLayout(rangeLayout);
		range.setText(TuxGuitar.getProperty("print.range"));
		dialogLayout.set(range, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final int minSelection = 1;
		final int maxSelection = song.countMeasureHeaders();

		UILabel fromLabel = uiFactory.createLabel(range);
		fromLabel.setText(TuxGuitar.getProperty("edit.from") + ":");
		rangeLayout.set(fromLabel, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		final UISpinner fromSpinner = uiFactory.createSpinner(range);
		fromSpinner.setMaximum(maxSelection);
		fromSpinner.setMinimum(minSelection);
		fromSpinner.setValue(minSelection);
		rangeLayout.set(fromSpinner, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 60f, null, null);

		UILabel toLabel = uiFactory.createLabel(range);
		toLabel.setText(TuxGuitar.getProperty("edit.to") + ":");
		rangeLayout.set(toLabel, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		final UISpinner toSpinner = uiFactory.createSpinner(range);
		toSpinner.setMinimum(minSelection);
		toSpinner.setMaximum(maxSelection);
		toSpinner.setValue(maxSelection);
		rangeLayout.set(toSpinner, 2, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 60f, null, null);

		UILabel zoomLabel = uiFactory.createLabel(range);
		zoomLabel.setText(TuxGuitar.getProperty("print.zoom") + ":");
		rangeLayout.set(zoomLabel, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		final UISpinner zoomSpinner = uiFactory.createSpinner(range);
		zoomSpinner.setMinimum(MIN_ZOOM_VALUE);
		zoomSpinner.setMaximum(MAX_ZOOM_VALUE);
		zoomSpinner.setValue(100);
		rangeLayout.set(zoomSpinner, 3, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 60f, null, null);

		//------------------DISPLAY OPTIONS------------------
		UITableLayout optionsLayout = new UITableLayout();
		UILegendPanel options = uiFactory.createLegendPanel(dialog);
		options.setLayout(optionsLayout);
		options.setText(TuxGuitar.getProperty("options"));
		dialogLayout.set(options, 2, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final UICheckBox tablatureEnabled = uiFactory.createCheckBox(options);
		tablatureEnabled.setText(TuxGuitar.getProperty("export.tablature-enabled"));
		tablatureEnabled.setSelected(true);
		optionsLayout.set(tablatureEnabled, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox scoreEnabled = uiFactory.createCheckBox(options);
		scoreEnabled.setText(TuxGuitar.getProperty("export.score-enabled"));
		scoreEnabled.setSelected(true);
		optionsLayout.set(scoreEnabled, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox chordNameEnabled = uiFactory.createCheckBox(options);
		chordNameEnabled.setText(TuxGuitar.getProperty("export.chord-name-enabled"));
		chordNameEnabled.setSelected(true);
		optionsLayout.set(chordNameEnabled, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox chordDiagramEnabled = uiFactory.createCheckBox(options);
		chordDiagramEnabled.setText(TuxGuitar.getProperty("export.chord-diagram-enabled"));
		chordDiagramEnabled.setSelected(true);
		optionsLayout.set(chordDiagramEnabled, 4, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox blackAndWhite = uiFactory.createCheckBox(options);
		blackAndWhite.setText(TuxGuitar.getProperty("export.black-and-white"));
		blackAndWhite.setSelected(true);
		optionsLayout.set(blackAndWhite, 5, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox compactMode = uiFactory.createCheckBox(options);
		compactMode.setText(TuxGuitar.getProperty("export.compact"));
		compactMode.setSelected(true);
		optionsLayout.set(compactMode, 6, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		tablatureEnabled.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				if (!tablatureEnabled.isSelected()) {
					scoreEnabled.setSelected(true);
				}
			}
		});
		scoreEnabled.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				if (!scoreEnabled.isSelected()) {
					tablatureEnabled.setSelected(true);
				}
			}
		});

		//------------------LAYOUT------------------
		UITableLayout layoutLayout = new UITableLayout();
		UILegendPanel layoutPanel = uiFactory.createLegendPanel(dialog);
		layoutPanel.setLayout(layoutLayout);
		layoutPanel.setText(TuxGuitar.getProperty("print.advanced.layout"));
		dialogLayout.set(layoutPanel, 3, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final UISpinner marginTopSpinner = this.addSpinnerRow(uiFactory, layoutLayout, layoutPanel, TuxGuitar.getProperty("print.advanced.margin.top"), 1, (int) advanced.getMarginTop(), 0, MAX_MARGIN_VALUE);
		final UISpinner marginBottomSpinner = this.addSpinnerRow(uiFactory, layoutLayout, layoutPanel, TuxGuitar.getProperty("print.advanced.margin.bottom"), 2, (int) advanced.getMarginBottom(), 0, MAX_MARGIN_VALUE);
		final UISpinner marginLeftSpinner = this.addSpinnerRow(uiFactory, layoutLayout, layoutPanel, TuxGuitar.getProperty("print.advanced.margin.left"), 3, (int) advanced.getMarginLeft(), 0, MAX_MARGIN_VALUE);
		final UISpinner marginRightSpinner = this.addSpinnerRow(uiFactory, layoutLayout, layoutPanel, TuxGuitar.getProperty("print.advanced.margin.right"), 4, (int) advanced.getMarginRight(), 0, MAX_MARGIN_VALUE);
		final UISpinner pageStartSpinner = this.addSpinnerRow(uiFactory, layoutLayout, layoutPanel, TuxGuitar.getProperty("print.advanced.page.start"), 5, advanced.getPageNumberStart(), 0, 9999);

		final UICheckBox pageBreakPerTrack = uiFactory.createCheckBox(layoutPanel);
		pageBreakPerTrack.setText(TuxGuitar.getProperty("print.advanced.page.break.per.track"));
		pageBreakPerTrack.setSelected(advanced.isPageBreakPerTrack());
		layoutLayout.set(pageBreakPerTrack, 6, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox repeatTitle = uiFactory.createCheckBox(layoutPanel);
		repeatTitle.setText(TuxGuitar.getProperty("print.advanced.repeat.title"));
		repeatTitle.setSelected(advanced.isRepeatTitleOnNewPage());
		layoutLayout.set(repeatTitle, 7, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox titleBlock = uiFactory.createCheckBox(layoutPanel);
		titleBlock.setText(TuxGuitar.getProperty("print.advanced.title.block"));
		titleBlock.setSelected(advanced.isTitleBlockEnabled());
		layoutLayout.set(titleBlock, 8, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox printTrackName = uiFactory.createCheckBox(layoutPanel);
		printTrackName.setText(TuxGuitar.getProperty("print.advanced.title.track"));
		printTrackName.setSelected(advanced.isPrintTrackName());
		layoutLayout.set(printTrackName, 9, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		final UICheckBox printTuning = uiFactory.createCheckBox(layoutPanel);
		printTuning.setText(TuxGuitar.getProperty("print.advanced.title.tuning"));
		printTuning.setSelected(advanced.isPrintTuning());
		layoutLayout.set(printTuning, 10, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		//------------------HEADER / FOOTER------------------
		UITableLayout headerFooterLayout = new UITableLayout();
		UILegendPanel headerFooterPanel = uiFactory.createLegendPanel(dialog);
		headerFooterPanel.setLayout(headerFooterLayout);
		headerFooterPanel.setText(TuxGuitar.getProperty("print.advanced.header-footer"));
		dialogLayout.set(headerFooterPanel, 3, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final UILabel headerSummary = uiFactory.createLabel(headerFooterPanel);
		headerSummary.setText(this.describeHeader(advanced));

		final UIButton headerDesign = uiFactory.createButton(headerFooterPanel);
		headerDesign.setText(TuxGuitar.getProperty("print.advanced.header.design"));
		headerFooterLayout.set(headerDesign, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 2);
		headerFooterLayout.set(headerSummary, 2, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false, 1, 2);

		headerDesign.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				new PrintAdvancedHeaderDialog().show(dialog, uiFactory, advanced, new Runnable() {
					public void run() {
						headerSummary.setText(describeHeader(advanced));
					}
				});
			}
		});

		final UITextField footerLeft = this.addTextFieldRow(uiFactory, headerFooterLayout, headerFooterPanel, TuxGuitar.getProperty("print.advanced.footer.left"), 3, advanced.getFooterLeft());
		final UITextField footerCenter = this.addTextFieldRow(uiFactory, headerFooterLayout, headerFooterPanel, TuxGuitar.getProperty("print.advanced.footer.center"), 4, advanced.getFooterCenter());
		final UITextField footerRight = this.addTextFieldRow(uiFactory, headerFooterLayout, headerFooterPanel, TuxGuitar.getProperty("print.advanced.footer.right"), 5, advanced.getFooterRight());

		UILabel hint = uiFactory.createLabel(headerFooterPanel);
		hint.setText(TuxGuitar.getProperty("print.advanced.placeholders"));
		headerFooterLayout.set(hint, 6, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false, 1, 2);

		//------------------HEADER STYLE------------------
		UITableLayout headerStyleLayout = new UITableLayout();
		UILegendPanel headerStylePanel = uiFactory.createLegendPanel(dialog);
		headerStylePanel.setLayout(headerStyleLayout);
		headerStylePanel.setText(TuxGuitar.getProperty("print.advanced.header.style"));
		dialogLayout.set(headerStylePanel, 4, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final UISpinner headerOffsetX = this.addSpinnerRow(uiFactory, headerStyleLayout, headerStylePanel, TuxGuitar.getProperty("print.advanced.header.offset.x"), 1, Math.round(advanced.getHeaderOffsetX()), -200, 200);
		final UISpinner headerOffsetY = this.addSpinnerRow(uiFactory, headerStyleLayout, headerStylePanel, TuxGuitar.getProperty("print.advanced.header.offset.y"), 2, Math.round(advanced.getHeaderOffsetY()), -60, 120);

		final UISpinner headerLineSpacing = this.addSpinnerRow(uiFactory, headerStyleLayout, headerStylePanel, TuxGuitar.getProperty("print.advanced.header.line.spacing"), 3, Math.round(advanced.getHeaderLineSpacing()), 0, 60);
		final UILabel headerStyleHint = uiFactory.createLabel(headerStylePanel);
		headerStyleHint.setText(TuxGuitar.getProperty("print.advanced.header.style.hint"));
		headerStyleLayout.set(headerStyleHint, 4, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false, 1, 2);

		//------------------WATERMARK------------------
		UITableLayout watermarkLayout = new UITableLayout();
		UILegendPanel watermarkPanel = uiFactory.createLegendPanel(dialog);
		watermarkPanel.setLayout(watermarkLayout);
		watermarkPanel.setText(TuxGuitar.getProperty("print.advanced.watermark"));
		dialogLayout.set(watermarkPanel, 4, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 200f, null, null);

		final UITextField watermarkText = this.addTextFieldRow(uiFactory, watermarkLayout, watermarkPanel, TuxGuitar.getProperty("print.advanced.watermark.text"), 1, advanced.getWatermarkText());
		final UISpinner watermarkOpacity = this.addSpinnerRow(uiFactory, watermarkLayout, watermarkPanel, TuxGuitar.getProperty("print.advanced.watermark.opacity"), 2, advanced.getWatermarkOpacity(), 0, 100);
		final UISpinner watermarkSize = this.addSpinnerRow(uiFactory, watermarkLayout, watermarkPanel, TuxGuitar.getProperty("print.advanced.watermark.size"), 3, (int) advanced.getWatermarkSize(), 8, 200);

		//------------------BUTTONS--------------------------
		UITableLayout buttonsLayout = new UITableLayout(0f);
		UIPanel buttons = uiFactory.createPanel(dialog, false);
		buttons.setLayout(buttonsLayout);
		dialogLayout.set(buttons, 5, 1, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, true, true, 1, 2);

		UIButton buttonOK = uiFactory.createButton(buttons);
		buttonOK.setText(TuxGuitar.getProperty("ok"));
		buttonOK.setDefaultButton();
		buttonOK.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				int style = 0;
				style |= (scoreEnabled.isSelected() ? TGLayout.DISPLAY_SCORE : 0);
				style |= (tablatureEnabled.isSelected() ? TGLayout.DISPLAY_TABLATURE : 0);
				style |= (chordNameEnabled.isSelected() ? TGLayout.DISPLAY_CHORD_NAME : 0);
				style |= (chordDiagramEnabled.isSelected() ? TGLayout.DISPLAY_CHORD_DIAGRAM : 0);
				style |= (blackAndWhite.isSelected() ? TGLayout.DISPLAY_MODE_BLACK_WHITE : 0);
				style |= (compactMode.isSelected() ? TGLayout.DISPLAY_COMPACT : 0);

				Integer selectedTrack = (!trackAllCheck.isSelected() ? trackCombo.getSelectedValue() : null);

				TGPrintSettings printSettings = new TGPrintSettings();
				printSettings.setTrackNumber(selectedTrack != null ? selectedTrack.intValue() : TGPrintSettings.ALL_TRACKS);
				printSettings.setFromMeasure(fromSpinner.getValue());
				printSettings.setToMeasure(toSpinner.getValue());
				printSettings.setStyle(style);

				advanced.setMarginTop(marginTopSpinner.getValue());
				advanced.setMarginBottom(marginBottomSpinner.getValue());
				advanced.setMarginLeft(marginLeftSpinner.getValue());
				advanced.setMarginRight(marginRightSpinner.getValue());
				advanced.setPageNumberStart(pageStartSpinner.getValue());
				advanced.setPageBreakPerTrack(pageBreakPerTrack.isSelected());
				advanced.setRepeatTitleOnNewPage(repeatTitle.isSelected());
				advanced.setTitleBlockEnabled(titleBlock.isSelected());
				advanced.setPrintTrackName(printTrackName.isSelected());
				advanced.setPrintTuning(printTuning.isSelected());
				advanced.setHeaderOffsetX(headerOffsetX.getValue());
				advanced.setHeaderOffsetY(headerOffsetY.getValue());
				advanced.setHeaderLineSpacing(headerLineSpacing.getValue());
				advanced.setFooterLeft(footerLeft.getText());
				advanced.setFooterCenter(footerCenter.getText());
				advanced.setFooterRight(footerRight.getText());
				advanced.setWatermarkText(watermarkText.getText());
				advanced.setWatermarkOpacity(watermarkOpacity.getValue());
				advanced.setWatermarkSize(watermarkSize.getValue());

				// The widget can no longer be read after dispose(), so take the zoom value first.
				int zoomValue = zoomSpinner.getValue();

				dialog.dispose();

				handler.updatePrintSettings(printSettings, zoomValue, advanced);
			}
		});
		buttonsLayout.set(buttonOK, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);

		UIButton buttonCancel = uiFactory.createButton(buttons);
		buttonCancel.setText(TuxGuitar.getProperty("cancel"));
		buttonCancel.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				dialog.dispose();
			}
		});
		buttonsLayout.set(buttonCancel, 1, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 80f, 25f, null);
		buttonsLayout.set(buttonCancel, UITableLayout.MARGIN_RIGHT, 0f);

		TGDialogUtil.openDialog(dialog, TGDialogUtil.OPEN_STYLE_CENTER | TGDialogUtil.OPEN_STYLE_PACK);
	}

	private String describeHeader(PrintAdvancedSettings advanced) {
		int count = 0;
		for (PrintAdvancedSettings.HeaderLine line : advanced.getHeaderLines()) {
			if (line.isPrintable()) {
				count++;
			}
		}
		return TuxGuitar.getProperty("print.advanced.header.summary") + " " + count + " " + TuxGuitar.getProperty("print.advanced.header.line.unit");
	}

	private UISpinner addSpinnerRow(UIFactory uiFactory, UITableLayout layout, UIContainer parent, String labelText, int row, int value, int minimum, int maximum) {
		UILabel label = uiFactory.createLabel(parent);
		label.setText(labelText + ":");
		layout.set(label, row, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		UISpinner spinner = uiFactory.createSpinner(parent);
		spinner.setMinimum(minimum);
		spinner.setMaximum(maximum);
		spinner.setValue(Math.max(minimum, Math.min(maximum, value)));
		layout.set(spinner, row, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 60f, null, null);

		return spinner;
	}

	private UITextField addTextFieldRow(UIFactory uiFactory, UITableLayout layout, UIContainer parent, String labelText, int row, String value) {
		UILabel label = uiFactory.createLabel(parent);
		label.setText(labelText + ":");
		layout.set(label, row, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

		UITextField field = uiFactory.createTextField(parent);
		field.setText(value != null ? value : "");
		layout.set(field, row, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 150f, null, null);

		return field;
	}
}

