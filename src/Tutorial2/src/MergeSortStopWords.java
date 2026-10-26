import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

public class MergeSortStopWords {
	private static class SortTask extends RecursiveAction {
		private final String[] words, tmp;
		private final int left, right, threshold;

		public SortTask(String[] words, String[] tmp, int left, int right, int threshold) {
			this.words = words;
			this.tmp = tmp;
			this.left = left;
			this.right = right;
			this.threshold = threshold;
		}

		@Override
		public void compute() {
			if (right - left + 1 <= threshold) {
				_serialSort(words, tmp, left, right);
				return;
			}

			int middle = left + (right - left) / 2;

			SortTask leftHand = new SortTask(words, tmp, left, middle, threshold);
			SortTask rightHand = new SortTask(words, tmp, middle + 1, right, threshold);
			invokeAll(leftHand, rightHand);
			merge(words, tmp, left, middle, right);
		}
	}

	private static void merge(String[] words, String[] tmp, int left, int middle, int right) {
		int i = left;
		int j = middle + 1;
		int k = left;
		while (i <= middle && j <= right) {
			if (words[i].compareTo(words[j]) <= 0)
				tmp[k++] = words[i++];
			else
				tmp[k++] = words[j++];
		}

		while (i <= middle)
			tmp[k++] = words[i++];

		while (j <= right)
			tmp[k++] = words[j++];

		System.arraycopy(tmp, left, words, left, right - left + 1);
	}

	private static void _serialSort(String[] words, String[] tmp, int left, int right) {
		if (left >= right)
			return;

		final int middle = left + (right - left) / 2;
		_serialSort(words, tmp, left, middle);
		_serialSort(words, tmp, middle + 1, right);
		merge(words, tmp, left, middle, right);
	}

	private static void serialSort(String[] words) {
		_serialSort(words, new String[words.length], 0, words.length - 1);
	}

	private static void parallelSort(String[] words, int processorsNum, int threshold) {
		if (words.length < 2)
			return;

		String[] tmp = new String[words.length];

		ForkJoinPool pool = new ForkJoinPool(processorsNum);

		try {
			pool.invoke(new SortTask(words, tmp, 0, words.length - 1, threshold));
		} finally {
			pool.close();
		}
	}

	private static String[] removeStopWords(String[] words, String[] stopWords) {
		final ArrayList<String> resultList = new ArrayList<>();

		for (String word : words) {
			if (!Arrays.stream(stopWords).anyMatch(word::equals)) {
				resultList.add(word);
			}
		}

		String[] result = new String[resultList.size()];
		result = resultList.toArray(result);
		return result;
	}

	public static void main(String[] args) {
		final String[] stopWords = {
				"a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "in", "is",
				"it", "of", "on", "or", "that", "the", "this", "to", "was", "were", "with"
		};
		final String[] words = { "banana", "that", "thing", "fruit", "console", "was" };

		System.out.println("-=-= Serial =-=-");
		String[] serial = words.clone();
		serialSort(serial);
		System.out.println("Ordered: " + Arrays.toString(serial));
		serial = removeStopWords(serial, stopWords);
		System.out.println("Removed stop words: " + Arrays.toString(serial));

		System.out.println("\n-=-= Parallel =-=-");
		String[] parallel = words.clone();
		int processorsNum = Runtime.getRuntime().availableProcessors();
		int threshold = 2;
		parallelSort(parallel, processorsNum, threshold);
		System.out.println("Ordered: " + Arrays.toString(parallel));
		parallel = removeStopWords(parallel, stopWords);
		System.out.println("Removed stop words: " + Arrays.toString(parallel));
	}
}
