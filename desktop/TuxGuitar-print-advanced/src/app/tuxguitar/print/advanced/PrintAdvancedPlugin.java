package app.tuxguitar.print.advanced;

import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.action.impl.file.TGPrintAction;
import app.tuxguitar.app.action.impl.file.TGPrintPreviewAction;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.plugin.TGPlugin;
import app.tuxguitar.util.plugin.TGPluginException;

/**
 * Advanced print plugin.
 *
 * Instead of adding new menu entries (the TuxGuitar menu is not extensible from
 * plugins), it replaces the built-in print actions. The existing File menu items,
 * toolbar buttons and keyboard shortcuts (Ctrl+P / Ctrl+Shift+P) then use the
 * advanced layout automatically.
 */
public class PrintAdvancedPlugin implements TGPlugin {

	public static final String MODULE_ID = "tuxguitar-print-advanced";

	public String getModuleId() {
		return MODULE_ID;
	}

	public void connect(TGContext context) throws TGPluginException {
		try {
			TGActionManager actionManager = TGActionManager.getInstance(context);

			actionManager.mapAction(TGPrintAction.NAME, new PrintAdvancedAction(context, TGPrintAction.NAME, false));
			actionManager.mapAction(TGPrintPreviewAction.NAME, new PrintAdvancedAction(context, TGPrintPreviewAction.NAME, true));

			if( Boolean.getBoolean("tuxguitar.print.advanced.debug") ) {
				System.out.println("[print-advanced] connected, replaced " + TGPrintAction.NAME + " / " + TGPrintPreviewAction.NAME);
			}
		} catch (Throwable throwable) {
			throw new TGPluginException(throwable.getMessage(), throwable);
		}
	}

	public void disconnect(TGContext context) throws TGPluginException {
		try {
			TGActionManager actionManager = TGActionManager.getInstance(context);

			actionManager.mapAction(TGPrintAction.NAME, new TGPrintAction(context));
			actionManager.mapAction(TGPrintPreviewAction.NAME, new TGPrintPreviewAction(context));
		} catch (Throwable throwable) {
			throw new TGPluginException(throwable.getMessage(), throwable);
		}
	}
}
