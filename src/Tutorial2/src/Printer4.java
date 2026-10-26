import java.util.Arrays;

public class Printer4 {
    public static void main(String[] args) {
        long[] array = new long[10]; // size 375500 already makes parallel execution slower
        for (int i = 0; i < array.length; i++) {
            array[i] = i;
        }

        System.out.println("Serial execution");
        long start = System.currentTimeMillis();
        long sumSquared = Arrays.stream(array).map(n -> n * n).sum();
        long end = System.currentTimeMillis();
        System.out.println("Sum squared: " + sumSquared);
        System.out.println("Execution time: " + (end - start) + " ms\n");

        System.out.println("Parallel execution");
        start = System.currentTimeMillis();
        sumSquared = Arrays.stream(array).parallel().map(n -> n * n).sum();
        end = System.currentTimeMillis();
        System.out.println("Sum squared: " + sumSquared);
        System.out.println("Execution time: " + (end - start) + " ms\n");
    }
}
