package data;

/** Selection and previously chosen options for one scripted choice list. */
public final class DialogueChoices {
    private int[] chosen;
    private int selectedIndex;

    /** Start a choice list with no chosen entries and selection zero. */
    public final void reset(int count) {
        this.selectedIndex = 0;
        this.chosen = new int[count];
    }

    public final void setSelectedIndex(int index) {
        this.selectedIndex = index;
    }

    public final int getSelectedIndex() {
        return this.selectedIndex;
    }

    /** Mark a zero-based choice as previously selected. */
    public final void markChosen(int index) {
        this.chosen[index] = 1;
    }

    /** Return one for a previously chosen option or zero otherwise. */
    public final int chosenValue(int index) {
        return this.chosen[index];
    }
}
