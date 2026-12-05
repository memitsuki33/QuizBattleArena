package quizbattlearena.algorithms;

import java.util.Arrays;

public class CountingSort {
    public static void countingSort(int[] arr) {
        if (arr == null || arr.length <= 1) {
            return;
        }

        // 1. Find the minimum and maximum values to determine the range
        int min = arr[0];
        int max = arr[0];
        for (int i = 0; i < arr.length; i++) {
            int num = arr[i];
            if (num < min) min = num;
            if (num > max) max = num;
        }

        int range = max - min + 1;
        int[] count = new int[range];
        int[] output = new int[arr.length];

        // 2. Store the frequency of each element (shifted by min)
        for (int i = 0; i < arr.length; i++) {
            count[arr[i] - min]++;
        }

        // 3. Convert counts into cumulative prefix sums (positions)
        for (int i = 1; i < range; i++) {
            count[i] += count[i - 1];
        }

        // 4. Build the output array from right to left to keep the sort stable
        for (int i = arr.length - 1; i >= 0; i--) {
            int current = arr[i];
            int position = count[current - min] - 1;
            output[position] = current;
            count[current - min]--;
        }

        // 5. Copy the sorted values back into the original array
        for (int i = 0; i < arr.length; i++) {
            arr[i] = output[i];
        }
    }

    public static void main(String[] args) {
        int[] data = {4, -2, 2, 8, -2, 3, 3, 1};
        System.out.println("Unsorted Array: " + Arrays.toString(data));
        countingSort(data);
        System.out.println("Sorted Array: " + Arrays.toString(data));
    }
}
