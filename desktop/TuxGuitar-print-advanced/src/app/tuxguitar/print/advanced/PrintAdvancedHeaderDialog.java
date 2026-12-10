package app.tuxguitar.print.advanced;

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.view.util.TGDialogUtil;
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
import app.tuxguitar.ui.widget.UISelectItem;
import app.tuxguitar.ui.widget.UISpinner;
import app.tuxguitar.ui.widget.UITextField;
import app.tuxguitar.ui.widget.UIWindow;

/**
 * Header designer: every header line can be enabled separately and has its own
 * text, alignment, font, size and weight, so the page header can have any number
 * of lines (up to {@link PrintAdvancedSettings#HEADER_LINE_COUNT}) with mixed styles.
 */
public class PrintAdvancedHeaderDialog {

	private static final int MIN_FONT_SIZE = 4;
	private static final int MAX_FONT_SIZE = 40;

	public void show(UIWindow parent, UIFactory uiFactory, final PrintAdvancedSettings settings, final Runnable onApply) {
		final UIWindow dialog = uiFactory.createWindow(parent, true, false);
		final UITableLayout dialogLayout = new UITableLayout();
		dialog.setLayout(dialogLayout);
		dialog.setText(TuxGuitar.getProperty("print.advanced.header.design"));

		UITableLayout linesLayout = new UITableLayout();
		UILegendPanel linesPanel = uiFactory.createLegendPanel(dialog);
		linesPanel.setLayout(linesLayout);
		linesPanel.setText(TuxGuitar.getProperty("print.advanced.header.lines"));
		dialogLayout.set(linesPanel, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

		// captions
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.line"), 1, 1);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.show"), 1, 2);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.text"), 1, 3);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.align"), 1, 4);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.font"), 1, 5);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.size"), 1, 6);
		this.addCaption(uiFactory, linesLayout, linesPanel, TuxGuitar.getProperty("print.advanced.header.caption.bold"), 1, 7);

		List<HeaderLineRow> rows = new ArrayList<HeaderLineRow>();
		List<PrintAdvancedSettings.HeaderLine> lines = settings.getHeaderLines();
		for (int i = 0; i < lines.size(); i++) {
			int row = (i + 2);
			PrintAdvancedSettings.HeaderLine line = lines.get(i);

			UILabel index = uiFactory.createLabel(linesPanel);
			index.setText(String.valueOf(i + 1));
			linesLayout.set(index, row, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

			UICheckBox enabled = uiFactory.createCheckBox(linesPanel);
			enabled.setSelected(line.isEnabled());
			linesLayout.set(enabled, row, 2, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

			UITextField text = uiFactory.createTextField(linesPanel);
			text.setText(line.getText());
			linesLayout.set(text, row, 3, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true, 1, 1, 190f, null, null);

			UIDropDownSelect<Integer> align = uiFactory.createDropDownSelect(linesPanel);
			align.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("print.advanced.align.left"), Integer.valueOf(PrintAdvancedSettings.ALIGN_LEFT)));
			align.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("print.advanced.align.center"), Integer.valueOf(PrintAdvancedSettings.ALIGN_CENTER)));
			align.addItem(new UISelectItem<Integer>(TuxGuitar.getProperty("print.advanced.align.right"), Integer.valueOf(PrintAdvancedSettings.ALIGN_RIGHT)));
			align.setSelectedValue(Integer.valueOf(line.getAlign()));
			linesLayout.set(align, row, 4, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, false, true, 1, 1, 76f, null, null);

			UITextField font = uiFactory.createTextField(linesPanel);
			font.setText(line.getFont());
			linesLayout.set(font, row, 5, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, false, true, 1, 1, 120f, null, null);

			UISpinner size = uiFactory.createSpinner(linesPanel);
			size.setMinimum(MIN_FONT_SIZE);
			size.setMaximum(MAX_FONT_SIZE);
			size.setValue(Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, Math.round(line.getFontSize()))));
			linesLayout.set(size, row, 6, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, false, true, 1, 1, 52f, null, null);

			UICheckBox bold = uiFactory.createCheckBox(linesPanel);
			bold.setSelected(line.isBold());
			linesLayout.set(bold, row, 7, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);

			rows.add(new HeaderLineRow(enabled, text, align, font, size, bold));
		}

		UILabel hint = uiFactory.createLabel(linesPanel);
		hint.setText(TuxGuitar.getProperty("print.advanced.header.design.hint"));
		linesLayout.set(hint, (lines.size() + 2), 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, false, 1, 7);

		UITableLayout buttonsLayout = new UITableLayout(0f);
		UIPanel buttons = uiFactory.createPanel(dialog, false);
		buttons.setLayout(buttonsLayout);
		dialogLayout.set(buttons, 2, 1, UITableLayout.ALIGN_RIGHT, UITableLayout.ALIGN_FILL, true, true);

		UIButton buttonOK = uiFactory.createButton(buttons);
		buttonOK.setText(TuxGuitar.getProperty("ok"));
		buttonOK.setDefaultButton();
		buttonOK.addSelectionListener(new UISelectionListener() {
			public void onSelect(UISelectionEvent event) {
				// read every widget before disposing the dialog
				List<PrintAdvancedSettings.HeaderLine> lines = settings.getHeaderLines();
				for (int i = 0; i < rows.size() && i < lines.size(); i++) {
					HeaderLineRow row = rows.get(i);
					PrintAdvancedSettings.HeaderLine line = lines.get(i);
					boolean enabled = row.enabled.isSelected();
					String text = row.text.getText();
					Integer align = row.align.getSelectedValue();
					String font = row.font.getText();
					int size = row.size.getValue();
					boolean bold = row.bold.isSelected();

					line.setEnabled(enabled);
					line.setText(text);
					line.setAlign(align != null ? align.intValue() : PrintAdvancedSettings.ALIGN_LEFT);
					line.setFont(font);
					line.setFontSize(size);
					line.setBold(bold);
				}

				dialog.dispose();

				if (onApply != null) {
					onApply.run();
				}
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

	private void addCaption(UIFactory uiFactory, UITableLayout layout, UILegendPanel parent, String text, int row, int column) {
		UILabel label = uiFactory.createLabel(parent);
		label.setText(text);
		layout.set(label, row, column, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_CENTER, false, true);
	}

	private static class HeaderLineRow {

		private UICheckBox enabled;
		private UITextField text;
		private UIDropDownSelect<Integer> align;
		private UITextField font;
		private UISpinner size;
		private UICheckBox bold;

		public HeaderLineRow(UICheckBox enabled, UITextField text, UIDropDownSelect<Integer> align, UITextField font, UISpinner size, UICheckBox bold) {
			this.enabled = enabled;
			this.text = text;
			this.align = align;
			this.font = font;
			this.size = size;
			this.bold = bold;
		}
	}
}
