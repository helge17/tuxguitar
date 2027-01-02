package app.tuxguitar.song.managers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGDuration;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTimeSignature;
import org.junit.jupiter.api.Test;

public class TestFreeForDuration {

	private final TGSongManager songMgr = new TGSongManager();

	private TGDuration duration(int value) {
		TGDuration duration = this.songMgr.getFactory().newDuration();
		duration.setValue(value);
		return duration;
	}

	@Test
	public void testFreeForDuration() {
		TGSong song = this.songMgr.newSong();
		this.songMgr.autoCompleteSilences(song);
		TGMeasure measure = song.getTrack(0).getMeasure(0);
		TGBeat beat = measure.getBeat(0);
		TGMeasureManager measureMgr = this.songMgr.getMeasureManager();
		assertTrue(measureMgr.isFreeForDuration(beat, 0, duration(TGDuration.QUARTER)));
		assertTrue(measureMgr.isFreeForDuration(beat, 0, duration(TGDuration.WHOLE)));

		// a note in first voice only
		TGNote note = this.songMgr.getFactory().newNote();
		note.setString(1);
		beat.getVoice(0).addNote(note);
		assertFalse(measureMgr.isFreeForDuration(beat, 0, duration(TGDuration.QUARTER)));
		assertTrue(measureMgr.isFreeForDuration(beat, 1, duration(TGDuration.QUARTER)));
	}

	@Test
	public void testDurationTooLong() {
		TGSong song = this.songMgr.newSong();
		TGTimeSignature timeSignature = this.songMgr.getFactory().newTimeSignature();
		timeSignature.setNumerator(3);
		timeSignature.getDenominator().setValue(TGDuration.QUARTER);
		this.songMgr.changeTimeSignature(song, song.getMeasureHeader(0), timeSignature, true);
		this.songMgr.autoCompleteSilences(song);
		TGBeat beat = song.getTrack(0).getMeasure(0).getBeat(0);
		assertFalse(this.songMgr.getMeasureManager().isFreeForDuration(beat, 0, duration(TGDuration.WHOLE)));
		assertTrue(this.songMgr.getMeasureManager().isFreeForDuration(beat, 0, duration(TGDuration.HALF)));
	}

	@Test
	public void testPrepareDurationForNewNote() {
		TGSong song = this.songMgr.newSong();
		this.songMgr.autoCompleteSilences(song);
		TGMeasure measure = song.getTrack(0).getMeasure(0);
		TGMeasureManager measureMgr = this.songMgr.getMeasureManager();
		TGBeat beat = measure.getBeat(0);

		// no note: whole rest is replaced
		measureMgr.prepareDurationForNewNote(beat, 0, duration(TGDuration.EIGHTH));
		assertTrue(beat.getVoice(0).getDuration().isEqual(duration(TGDuration.EIGHTH)));
		assertTrue(measureMgr.getMeasureErrors(measure).isEmpty());

		// there is a note: no change
		TGNote note = this.songMgr.getFactory().newNote();
		note.setString(1);
		measureMgr.addNote(beat, note, 0);
		measureMgr.prepareDurationForNewNote(beat, 0, duration(TGDuration.QUARTER));
		assertTrue(beat.getVoice(0).getDuration().isEqual(duration(TGDuration.EIGHTH)));
	}
}
