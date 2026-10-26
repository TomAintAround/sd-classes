import java.util.Arrays;

public class Printer2 {
    public static void main(String[] args) {
        long[] array = new long[10]; // size 375500 already makes parallel execution slower
        for (int i = 0; i < array.length; i++) {
            array[i] = i;
        }

        System.out.println("Serial execution");
        long start = System.currentTimeMillis();
        long sum = Arrays.stream(array).sum();
        long end = System.currentTimeMillis();
        System.out.println("Sum: " + sum);
        System.out.println("Execution time: " + (end - start) + " ms\n");

        System.out.println("Parallel execution");
        start = System.currentTimeMillis();
        sum = Arrays.stream(array).parallel().sum();
        end = System.currentTimeMillis();
        System.out.println("Sum: " + sum);
        System.out.println("Execution time: " + (end - start) + " ms\n");
    }
}
