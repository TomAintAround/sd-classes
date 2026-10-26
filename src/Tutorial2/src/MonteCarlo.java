import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.LongStream;

class Dart {
	private double x = ThreadLocalRandom.current().nextDouble();
	private double y = ThreadLocalRandom.current().nextDouble();

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}
}

public class MonteCarlo {
	public static void main(String[] args) {
		long numDarts = 10 * (long) Math.pow(10, 10);

		long start = System.currentTimeMillis();
		double pi = 4.0 * LongStream.range(0, numDarts).mapToObj(d -> new Dart())
				.filter(n -> dist(n.getX(), n.getY()) <= 1.0).count() / numDarts;
		long end = System.currentTimeMillis();
		System.out.println("Execution time (serial): " + (end - start) + " ms");

		start = System.currentTimeMillis();
		pi = 4.0 * LongStream.range(0, numDarts).parallel().mapToObj(d -> new Dart())
				.filter(n -> dist(n.getX(), n.getY()) <= 1.0).count() / numDarts;
		end = System.currentTimeMillis();
		System.out.println("Execution time (parallel): " + (end - start) + " ms");

		System.out.println("Pi: " + pi);
	}

	public static double dist(double x, double y) {
		return Math.sqrt(x * x + y * y);
	}
}
