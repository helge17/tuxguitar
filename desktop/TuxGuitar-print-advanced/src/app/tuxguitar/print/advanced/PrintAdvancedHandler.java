package app.tuxguitar.print.advanced;

import app.tuxguitar.graphics.control.print.TGPrintSettings;

public interface PrintAdvancedHandler {

	void updatePrintSettings(TGPrintSettings settings, int zoomValue, PrintAdvancedSettings advanced);
}
