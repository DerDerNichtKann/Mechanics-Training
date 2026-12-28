package ch.scrims.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.DoubleStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeriesTest {
	private static Series series(double... values) {
		return Series.of(DoubleStream.of(values).boxed().toList());
	}

	@Test
	void fallingTicksCountAsImprovement() {
		assertEquals(0.25, series(4, 2).change(true));
		assertEquals(-0.25, series(4, 2).change(false));
	}

	@Test
	void candlesCoverEveryValueAndConnect() {
		List<Series.Candle> candles = series(1, 2, 3, 4, 5, 6, 7).candles(3);
		assertEquals(0, candles.getFirst().from());
		assertEquals(7, candles.getLast().to());
		assertEquals(candles.get(0).close(), candles.get(1).open());
	}
}
