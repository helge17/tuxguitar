package app.tuxguitar.song.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGDuration;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGVoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TestCopyVoiceToMeasureEnd {

	private TGSongManager songMgr;
	private TGMeasureManager measureMgr;
	private TGMeasure measure;

	// 4/4 measure, filled with rests
	@BeforeEach
	public void setUp() {
		this.songMgr = new TGSongManager();
		this.measureMgr = this.songMgr.getMeasureManager();
		this.measure = this.songMgr.newSong().getTrack(0).getMeasure(0);
		for (TGBeat beat : this.measure.getBeats().toArray(new TGBeat[0])) {
			this.measure.removeBeat(beat);
		}
		this.measureMgr.autoCompleteSilences(this.measure);
	}

	private TGVoice addNote(long quarters, int durationValue, int voiceIndex, int string, int fret) {
		long start = this.measure.getPreciseStart() + quarters * TGDuration.WHOLE_PRECISE_DURATION / 4;
		TGBeat beat = this.measureMgr.getBeatPrecise(this.measure, start);
		if (beat == null) {
			beat = this.songMgr.getFactory().newBeat();
			beat.setPreciseStart(start);
			this.measure.addBeat(beat);
		}
		TGNote note = this.songMgr.getFactory().newNote();
		note.setString(string);
		note.setValue(fret);
		beat.getVoice(voiceIndex).addNote(note);
		beat.getVoice(voiceIndex).getDuration().setValue(durationValue);
		return beat.getVoice(voiceIndex);
	}

	private void clearMeasure() {
		for (TGBeat beat : this.measure.getBeats().toArray(new TGBeat[0])) {
			this.measure.removeBeat(beat);
		}
	}

	private void checkNote(int beatIndex, int voiceIndex, int durationValue, int string, int fret) {
		TGVoice voice = this.measure.getBeat(beatIndex).getVoice(voiceIndex);
		assertEquals(1, voice.countNotes());
		assertEquals(durationValue, voice.getDuration().getValue());
		assertEquals(string, voice.getNote(0).getString());
		assertEquals(fret, voice.getNote(0).getValue());
	}

	@Test
	public void testFillMeasure() {
		clearMeasure();
		TGVoice voice = addNote(0, TGDuration.QUARTER, 0, 2, 5);
		this.measureMgr.autoCompleteSilences(this.measure);
		for (int i = 1; i < 4; i++) {
			assertTrue(this.measureMgr.copyVoiceToMeasureEnd(voice, this.measure));
			checkNote(i, 0, TGDuration.QUARTER, 2, 5);
			assertTrue(this.measureMgr.getMeasureErrors(this.measure).isEmpty());
		}
		// measure is full
		assertFalse(this.measureMgr.copyVoiceToMeasureEnd(voice, this.measure));
		assertEquals(4, this.measure.countBeats());
	}

	@Test
	public void testCopyAfterLastNote() {
		clearMeasure();
		TGVoice first = addNote(0, TGDuration.EIGHTH, 0, 1, 3);
		first.getNote(0).setTiedNote(true);
		first.getNote(0).getEffect().setPalmMute(true);
		addNote(1, TGDuration.QUARTER, 0, 2, 7);
		this.measureMgr.autoCompleteSilences(this.measure);
		assertTrue(this.measureMgr.copyVoiceToMeasureEnd(first, this.measure));

		// eighth note, eighth rest, quarter note, then the copy
		checkNote(0, 0, TGDuration.EIGHTH, 1, 3);
		checkNote(2, 0, TGDuration.QUARTER, 2, 7);
		checkNote(3, 0, TGDuration.EIGHTH, 1, 3);
		TGNote copy = this.measure.getBeat(3).getVoice(0).getNote(0);
		assertFalse(copy.isTiedNote());
		assertTrue(copy.getEffect().isPalmMute());
		assertTrue(first.getNote(0).isTiedNote());
	}

	@Test
	public void testNotEnoughSpace() {
		clearMeasure();
		TGVoice half = addNote(0, TGDuration.HALF, 0, 1, 3);
		addNote(2, TGDuration.QUARTER, 0, 1, 5);
		this.measureMgr.autoCompleteSilences(this.measure);
		int nbBeats = this.measure.countBeats();
		assertFalse(this.measureMgr.copyVoiceToMeasureEnd(half, this.measure));
		assertEquals(nbBeats, this.measure.countBeats());
	}

	@Test
	public void testRestIsNotCopied() {
		assertFalse(this.measureMgr.copyVoiceToMeasureEnd(this.measure.getBeat(0).getVoice(0), this.measure));
	}

	@Test
	public void testOtherVoiceIsKept() {
		clearMeasure();
		TGVoice voice = addNote(0, TGDuration.QUARTER, 0, 1, 3);
		addNote(0, TGDuration.HALF, 1, 6, 0);
		addNote(2, TGDuration.HALF, 1, 6, 2);
		this.measureMgr.autoCompleteSilences(this.measure);
		for (int i = 0; i < 3; i++) {
			assertTrue(this.measureMgr.copyVoiceToMeasureEnd(voice, this.measure));
		}
		assertEquals(4, this.measure.countBeats());
		for (int i = 0; i < 4; i++) {
			checkNote(i, 0, TGDuration.QUARTER, 1, 3);
		}
		checkNote(0, 1, TGDuration.HALF, 6, 0);
		checkNote(2, 1, TGDuration.HALF, 6, 2);
		assertTrue(this.measureMgr.getMeasureErrors(this.measure).isEmpty());
	}

	@Test
	public void testCopyToNextMeasure() {
		clearMeasure();
		TGVoice voice = addNote(0, TGDuration.WHOLE, 0, 1, 3);
		this.songMgr.addNewMeasureBeforeEnd(this.measure.getTrack().getSong());
		TGMeasure next = this.measure.getTrack().getMeasure(1);
		this.measureMgr.autoCompleteSilences(next);
		assertFalse(this.measureMgr.canCopyVoiceToMeasureEnd(voice, this.measure));
		assertEquals(null, this.measureMgr.getNextBeatWithNotes(voice.getBeat(), 0));

		assertTrue(this.measureMgr.copyVoiceToMeasureEnd(voice, next));
		assertEquals(1, next.countBeats());
		assertEquals(3, next.getBeat(0).getVoice(0).getNote(0).getValue());
		assertEquals(next.getBeat(0), this.measureMgr.getNextBeatWithNotes(voice.getBeat(), 0));
	}
}
