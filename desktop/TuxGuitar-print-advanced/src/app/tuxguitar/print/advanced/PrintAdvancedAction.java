package app.tuxguitar.print.advanced;

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.app.action.impl.view.TGOpenViewAction;
import app.tuxguitar.app.printer.PrintController;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.controller.TGOpenViewController;
import app.tuxguitar.app.view.controller.TGViewContext;
import app.tuxguitar.app.view.dialog.printer.TGPrintPreviewDialog;
import app.tuxguitar.app.view.dialog.printer.TGPrintPreviewDialogController;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.graphics.control.TGFactoryImpl;
import app.tuxguitar.graphics.control.print.TGPrintDocument;
import app.tuxguitar.graphics.control.print.TGPrintPainter;
import app.tuxguitar.graphics.control.print.TGPrintSettings;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UIDisposeEvent;
import app.tuxguitar.ui.event.UIDisposeListener;
import app.tuxguitar.ui.printer.UIPrinter;
import app.tuxguitar.ui.printer.UIPrinterJob;
import app.tuxguitar.ui.printer.UIPrinterPage;
import app.tuxguitar.ui.resource.UIImage;
import app.tuxguitar.ui.resource.UIInset;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.resource.UIRectangle;
import app.tuxguitar.ui.resource.UISize;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGSynchronizer;

/**
 * Replaces the stock print / print-preview actions, using {@link PrintAdvancedLayout}
 * so the advanced options (page header, footer, margins, page numbering, watermark,
 * multiple tracks per page) are applied.
 */
public class PrintAdvancedAction extends TGActionBase {

	public static final String ATTRIBUTE_PRINTER = UIPrinter.class.getName();

	private static final int PREVIEW_WIDTH = 850;
	private static final int PREVIEW_HEIGHT = 1050;

	private boolean preview;

	public PrintAdvancedAction(TGContext context, String name, boolean preview) {
		super(context, name);

		this.preview = preview;
	}

	protected void processAction(TGActionContext context) {
		// Always resolve the document that is loaded right now, so a print started after
		// opening / switching to another song can never fall back to the previous one.
		this.refreshDocument(context);

		TGPrintSettings styles = context.getAttribute(TGPrintSettings.ATTRIBUTE_PRINT_STYLES);
		if (styles == null) {
			this.configureStyles(context);
			return;
		}

		Integer zoomValue = context.getAttribute(TGPrintSettings.ATTRIBUTE_PRINT_ZOOM);
		if (zoomValue == null) {
			zoomValue = Integer.valueOf(100);
		}

		PrintAdvancedSettings advanced = PrintAdvancedSettings.load(this.getContext());

		if (this.preview) {
			this.processPreview(context, styles, advanced, zoomValue.intValue());
			return;
		}

		UIPrinter printer = context.getAttribute(ATTRIBUTE_PRINTER);
		if (printer != null && printer.isDisposed()) {
			// a printer handle left over from an earlier job must not be reused
			printer = null;
			context.setAttribute(ATTRIBUTE_PRINTER, null);
		}
		if (printer == null) {
			this.configurePrinter(context);
			return;
		}

		this.processPrint(context, styles, advanced, zoomValue.intValue(), printer);
	}

	/** Points the action context at the song that is currently loaded in the editor. */
	private TGSong refreshDocument(TGActionContext context) {
		TGDocumentManager documentManager = TGDocumentManager.getInstance(this.getContext());
		TGSong currentSong = (documentManager != null ? documentManager.getSong() : null);
		TGSong contextSong = context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG);
		TGSong song = (currentSong != null ? currentSong : contextSong);

		if (song != null) {
			context.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG, song);
		}
		if (documentManager != null && documentManager.getSongManager() != null) {
			context.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG_MANAGER, documentManager.getSongManager());
		}

		if (Boolean.getBoolean("tuxguitar.print.advanced.debug")) {
			System.out.println("[print-advanced] song: current=" + describeSong(currentSong) + " context=" + describeSong(contextSong));
		}
		return song;
	}

	/** Song manager of the loaded document, so cloned measures belong to the same document. */
	private TGSongManager getCurrentSongManager() {
		TGDocumentManager documentManager = TGDocumentManager.getInstance(this.getContext());
		if (documentManager != null && documentManager.getSongManager() != null) {
			return documentManager.getSongManager();
		}
		return new TGSongManager(new TGFactoryImpl());
	}

	private String describeSong(TGSong song) {		if (song == null) {
			return "<null>";
		}
		return "'" + song.getName() + "'#" + Integer.toHexString(System.identityHashCode(song));
	}

	/** Fresh action context for the next stage, so nothing from an older document survives. */
	private TGActionContext createNextContext(TGActionContext previous) {
		try {
			TGActionContext next = TGActionManager.getInstance(this.getContext()).createActionContext();
			if (next != null) {
				return next;
			}
		} catch (Throwable throwable) {
			throwable.printStackTrace();
		}
		return previous;
	}

	public void configureStyles(final TGActionContext context) {
		context.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGOpenViewController() {
			public void openView(TGViewContext viewContext) {
				new PrintAdvancedDialog().show(viewContext, new PrintAdvancedHandler() {
					public void updatePrintSettings(TGPrintSettings settings, int zoomValue, PrintAdvancedSettings advanced) {
						try {
							advanced.save(getContext());
						} catch (Throwable throwable) {
							throwable.printStackTrace();
						}

						TGActionContext next = createNextContext(context);
						next.setAttribute(TGPrintSettings.ATTRIBUTE_PRINT_STYLES, settings);
						next.setAttribute(TGPrintSettings.ATTRIBUTE_PRINT_ZOOM, Integer.valueOf(zoomValue));

						executeActionInNewThread(getName(), next);
					}
				});
			}
		});
		executeActionInNewThread(TGOpenViewAction.NAME, context);
	}

	public void configurePrinter(final TGActionContext context) {
		context.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new app.tuxguitar.app.view.dialog.printer.TGPrinterChooserDialogController());
		context.setAttribute(app.tuxguitar.app.view.dialog.printer.TGPrinterChooserDialog.ATTRIBUTE_HANDLER, new app.tuxguitar.app.view.dialog.printer.TGPrinterChooserHandler() {
			public void updatePrinter(UIPrinter printer) {
				context.setAttribute(ATTRIBUTE_PRINTER, printer);

				executeActionInNewThread(getName(), context);
			}
		});
		executeActionInNewThread(TGOpenViewAction.NAME, context);
	}

	private void processPrint(TGActionContext context, TGPrintSettings styles, PrintAdvancedSettings advanced, int zoomValue, UIPrinter printer) {
		TGSongManager manager = this.getCurrentSongManager();
		TGSong sourceSong = this.refreshDocument(context);
		if (sourceSong == null) {
			return;
		}
		TGSong targetSong = sourceSong.clone(manager.getFactory());

		float dpiScale = (printer.getDpiScale() != null ? printer.getDpiScale().floatValue() : 1f);
		float dpiFontScale = (printer.getDpiFontScale() != null ? printer.getDpiFontScale().floatValue() : 1f);
		float scale = ((float) zoomValue) / 100f;

		UIRectangle bounds = printer.getBounds();
		UISize pageSize = new UISize(bounds.getWidth(), bounds.getHeight());
		UIInset pageMargins = new UIInset(
			(advanced.getMarginTop() * dpiScale),
			(advanced.getMarginLeft() * dpiScale),
			(advanced.getMarginRight() * dpiScale),
			(advanced.getMarginBottom() * dpiScale)
		);

		PrintController controller = new PrintController(this.getContext(), targetSong, manager, printer.getResourceFactory());
		PrintAdvancedLayout layout = new PrintAdvancedLayout(controller, styles, advanced);
		layout.loadStyles((dpiScale * scale), (dpiFontScale * scale));
		layout.updateSong();
		layout.makeDocument(new PrintDocumentImpl(layout, printer, pageSize, pageMargins));
		layout.getResourceBuffer().disposeAllResources();
	}

	private void processPreview(TGActionContext context, TGPrintSettings styles, PrintAdvancedSettings advanced, int zoomValue) {
		TGSongManager manager = this.getCurrentSongManager();
		TGSong sourceSong = this.refreshDocument(context);
		if (sourceSong == null) {
			return;
		}
		TGSong targetSong = sourceSong.clone(manager.getFactory());

		UISize pageSize = new UISize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
		UIInset pageMargins = new UIInset(
			advanced.getMarginTop(),
			advanced.getMarginLeft(),
			advanced.getMarginRight(),
			advanced.getMarginBottom()
		);

		PrintController controller = new PrintController(this.getContext(), targetSong, manager, this.getUIFactory());
		PrintAdvancedLayout layout = new PrintAdvancedLayout(controller, styles, advanced);
		layout.loadStyles(((float) zoomValue) / 100f);
		layout.updateSong();
		layout.makeDocument(new PreviewDocumentImpl(pageSize, pageMargins));
		layout.getResourceBuffer().disposeAllResources();
	}

	public void executeActionInNewThread(final String id, final TGActionContext context) {
		new Thread(new Runnable() {
			public void run() {
				try {
					TGActionManager.getInstance(getContext()).execute(id, context);
				} catch (Throwable throwable) {
					throwable.printStackTrace();
				}
			}
		}).start();
	}

	public UIFactory getUIFactory() {
		return TGApplication.getInstance(this.getContext()).getFactory();
	}

	private class PrintDocumentImpl implements TGPrintDocument {

		private TGPrintPainter painter;
		private PrintAdvancedLayout layout;
		private UIPrinter printer;
		private UIPrinterJob printerJob;
		private UIPrinterPage printerPage;

		private UISize size;
		private UIInset margins;

		public PrintDocumentImpl(PrintAdvancedLayout layout, UIPrinter printer, UISize size, UIInset margins) {
			this.layout = layout;
			this.printer = printer;
			this.size = size;
			this.margins = margins;
			this.painter = new TGPrintPainter();
		}

		public UIPainter getPainter() {
			return this.painter;
		}

		public UISize getSize() {
			return this.size;
		}

		public UIInset getMargins() {
			return this.margins;
		}

		public void pageStart() {
			if (this.printerJob != null && !this.printerJob.isDisposed()) {
				this.printerPage = this.printerJob.createPage();
				this.painter.setHandle(this.printerPage.getPainter());
			}
		}

		public void pageFinish() {
			if (this.printerPage != null && !this.printerPage.isDisposed()) {
				this.printerPage.dispose();
			}
		}

		public void start() {
			this.printerJob = this.printer.createJob(this.getJobName());
		}

		public void finish() {
			if (this.printerJob != null && !this.printerJob.isDisposed()) {
				this.printerJob.dispose();
				this.printerJob = null;

				TGSynchronizer.getInstance(getContext()).executeLater(new Runnable() {
					public void run() {
						dispose();
					}
				});
			}
		}

		public boolean isTransparentBackground() {
			return true;
		}

		public boolean isPaintable(int page) {
			Integer startPage = this.printer.getStartPage();
			if (startPage != null && startPage.intValue() > 0 && startPage.intValue() > page) {
				return false;
			}

			Integer endPage = this.printer.getEndPage();
			if (endPage != null && endPage.intValue() > 0 && endPage.intValue() < page) {
				return false;
			}
			return true;
		}

		public String getJobName() {
			String prefix = TGApplication.NAME;
			String song = this.layout.getSong().getName();
			return (song != null && song.length() > 0 ? (prefix + "-" + song) : prefix);
		}

		public void dispose() {
			if (!this.printer.isDisposed()) {
				this.printer.dispose();
			}
		}
	}

	private class PreviewDocumentImpl implements TGPrintDocument {

		private TGPrintPainter painter;
		private UISize size;
		private UIInset margins;
		private List<UIImage> pages;

		public PreviewDocumentImpl(UISize size, UIInset margins) {
			this.size = size;
			this.margins = margins;
			this.pages = new ArrayList<UIImage>();
			this.painter = new TGPrintPainter();
		}

		public UIPainter getPainter() {
			return this.painter;
		}

		public UISize getSize() {
			return this.size;
		}

		public UIInset getMargins() {
			return this.margins;
		}

		public void pageStart() {
			UIFactory factory = getUIFactory();
			UIImage page = factory.createImage(this.size.getWidth(), this.size.getHeight());
			this.painter.setHandle(page.createPainter());
			this.pages.add(page);
		}

		public void pageFinish() {
			this.painter.dispose();
		}

		public void start() {
			// nothing to do
		}

		public void finish() {
			final UISize size = this.size;
			final List<UIImage> pages = this.pages;

			TGActionContext context = TGActionManager.getInstance(getContext()).createActionContext();
			context.setAttribute(TGOpenViewAction.ATTRIBUTE_CONTROLLER, new TGPrintPreviewDialogController());
			context.setAttribute(TGPrintPreviewDialog.ATTRIBUTE_PAGES, pages);
			context.setAttribute(TGPrintPreviewDialog.ATTRIBUTE_SIZE, size);
			context.setAttribute(TGViewContext.ATTRIBUTE_DISPOSE_LISTENER, new UIDisposeListener() {
				public void onDispose(UIDisposeEvent event) {
					for (UIImage uiImage : pages) {
						uiImage.dispose();
					}
				}
			});

			try {
				TGActionManager.getInstance(getContext()).execute(TGOpenViewAction.NAME, context);
			} catch (Throwable throwable) {
				throwable.printStackTrace();
			}
		}

		public boolean isTransparentBackground() {
			return false;
		}

		public boolean isPaintable(int page) {
			return true;
		}
	}
}
