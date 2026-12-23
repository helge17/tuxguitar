package app.tuxguitar.io.tg;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import app.tuxguitar.io.base.TGSongReader;
import app.tuxguitar.io.base.TGSongReaderHandle;
import app.tuxguitar.io.base.TGSongStreamContext;
import app.tuxguitar.io.base.TGSongWriter;
import app.tuxguitar.io.base.TGSongWriterHandle;
import app.tuxguitar.song.managers.TGSongManager;
import app.tuxguitar.song.models.TGSong;

import org.junit.jupiter.api.Test;

/* Check alternative endings are kept when a song is saved to an old .tg format, and read again
 */

public class TestRepeatAlternative {

	@Test
	public void testVersion10() throws Exception {
		checkRepeatAlternatives(new app.tuxguitar.io.tg.v10.TGSongWriterImpl(), new app.tuxguitar.io.tg.v10.TGSongReaderImpl());
	}

	@Test
	public void testVersion11() throws Exception {
		checkRepeatAlternatives(new app.tuxguitar.io.tg.v11.TGSongWriterImpl(), new app.tuxguitar.io.tg.v11.TGSongReaderImpl());
	}

	@Test
	public void testVersion12() throws Exception {
		checkRepeatAlternatives(new app.tuxguitar.io.tg.v12.TGSongWriterImpl(), new app.tuxguitar.io.tg.v12.TGSongReaderImpl());
	}

	@Test
	public void testVersion13() throws Exception {
		checkRepeatAlternatives(new app.tuxguitar.io.tg.v13.TGSongWriterImpl(), new app.tuxguitar.io.tg.v13.TGSongReaderImpl());
	}

	@Test
	public void testVersion15() throws Exception {
		checkRepeatAlternatives(new app.tuxguitar.io.tg.v15.TGSongWriterImpl(), new app.tuxguitar.io.tg.v15.TGSongReaderImpl());
	}

	private void checkRepeatAlternatives(TGSongWriter writer, TGSongReader reader) throws Exception {
		TGSongManager songManager = new TGSongManager();
		// one bit per alternative ending: each of the 8 endings alone, then all of them
		int[] repeatAlternatives = { 1, 2, 4, 8, 16, 32, 64, 128, 255 };
		for (int repeatAlternative : repeatAlternatives) {
			TGSong song = songManager.newSong();
			song.getMeasureHeader(0).setRepeatAlternative(repeatAlternative);

			ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
			TGSongWriterHandle handleWrite = new TGSongWriterHandle();
			handleWrite.setFactory(songManager.getFactory());
			handleWrite.setContext(new TGSongStreamContext());
			handleWrite.setSong(song);
			handleWrite.setOutputStream(outputStream);
			writer.write(handleWrite);

			TGSongReaderHandle handleRead = new TGSongReaderHandle();
			handleRead.setFactory(songManager.getFactory());
			handleRead.setContext(new TGSongStreamContext());
			handleRead.setInputStream(new ByteArrayInputStream(outputStream.toByteArray()));
			reader.read(handleRead);
			assertEquals(repeatAlternative, handleRead.getSong().getMeasureHeader(0).getRepeatAlternative());
		}
	}
}
