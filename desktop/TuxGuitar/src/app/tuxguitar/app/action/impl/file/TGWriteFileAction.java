package app.tuxguitar.app.action.impl.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.action.TGActionException;
import app.tuxguitar.action.TGActionManager;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.editor.action.file.TGWriteSongAction;
import app.tuxguitar.io.base.TGFileFormat;
import app.tuxguitar.io.base.TGFileFormatManager;
import app.tuxguitar.io.base.TGFileFormatUtils;
import app.tuxguitar.util.TGContext;

public class TGWriteFileAction extends TGActionBase {

	public static final String NAME = "action.file.write";

	public static final String ATTRIBUTE_FILE_NAME = "fileName";
	public static final String ATTRIBUTE_NATIVE_FILE_FORMAT = "nativeFileFormat";

	public TGWriteFileAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context){
		try {
			String fileName = context.getAttribute(ATTRIBUTE_FILE_NAME);
			Path targetPath = Paths.get(fileName);

			// try to create a tmp file in default tmp folder
			Path tmpPath = null;
			try {
				tmpPath = Files.createTempFile("tuxguitar", null);
			} catch (Throwable e) {
				// if it failed, try to create the tmp file in target folder
				tmpPath = Paths.get(fileName + ".tmp");
			}
			if (tmpPath == null) {
				throw new IOException();
			}

			// write song to tmp file
			context.setAttribute(TGWriteSongAction.ATTRIBUTE_OUTPUT_STREAM, Files.newOutputStream(tmpPath));
			String formatCode = TGFileFormatUtils.getFileFormatCode(fileName);
			context.setAttribute(TGWriteSongAction.ATTRIBUTE_FORMAT_CODE, formatCode);
			boolean isNativeFormat;
			TGFileFormat fileFormat = context.getAttribute(TGWriteSongAction.ATTRIBUTE_FORMAT);
			if (fileFormat != null) {
				isNativeFormat = TGFileFormatManager.getInstance(getContext()).isNativeFileFormat(fileFormat);
			} else {
				isNativeFormat = TGFileFormatManager.getInstance(getContext()).isNativeFileFormat(formatCode);
			}
			context.setAttribute(ATTRIBUTE_NATIVE_FILE_FORMAT, isNativeFormat);

			TGActionManager tgActionManager = TGActionManager.getInstance(getContext());
			tgActionManager.execute(TGWriteSongAction.NAME, context);

			// when tmp file is successfully created, move to target destination
			boolean OK = false;
			try {
				// at first, try with "atomic" option set
				Files.move(tmpPath, targetPath, StandardCopyOption.ATOMIC_MOVE);
				OK = true;
			} catch (Throwable e) {
				// do nothing
			}
			if (!OK) {
				// if atomic move failed, try standard move
				try {
					Files.deleteIfExists(targetPath);
					Files.move(tmpPath, targetPath);
					OK = true;
				} catch (Throwable e) {
					// do nothing
				}
			}
			if (!OK) {
				// if standard move failed, try overwriting
				try {
					Files.copy(tmpPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
					OK = true;
				} catch (Throwable e) {
					// do nothing
				}
			}

			Files.deleteIfExists(tmpPath);
			if (!OK) {
				throw new IOException();
			}

		} catch (IOException e) {
			throw new TGActionException(e);
		}
	}
}
