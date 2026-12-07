package scene;

import data.SaveData;

/**
 * The storeroom parts that the player has not placed on the grid.
 *
 * Part IDs 1 to 4 are mirror pieces for cell codes 3 to 6. Part 5 is a
 * floorboard and part 6 is the hammer. Zero marks an empty slot.
 *
 * The slot array is saved when the storeroom closes. The available array
 * lists the nonzero parts in slot order for the tray. Some operations
 * make both fields refer to the same array. Later changes then affect
 * both views of the parts. That sharing is original behavior.
 */
final class StoreroomParts {
    static final int PART_FLOORBOARD = 5;
    static final int PART_HAMMER = 6;

    int[] slots = new int[20];
    int[] available;

    /** Load the save's twenty part slots and list the nonzero parts. */
    void load(SaveData save) {
        slots = new int[20];

        for (int slot = 0; slot < slots.length; slot++) {
            slots[slot] = 0;
        }

        int count = 0;

        for (int slot = 0; slot < 20; slot++) {
            slots[slot] = save.getStoreroom().getPart(slot);
            if (slots[slot] != 0) {
                count++;
            }
        }

        available = new int[count];
        count = 0;

        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != 0) {
                available[count] = slots[slot];
                count++;
            }
        }
    }

    /**
     * Put a part into the first empty slot.
     *
     * Nothing changes when no slot is empty. That happens when the slots
     * are the available array and hold no zero.
     */
    void returnToSlot(int partId) {
        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] == 0) {
                slots[slot] = partId;
                return;
            }
        }
    }

    /**
     * Append a part to the available list. The slots then share that list.
     */
    void append(int partId) {
        slots = available;
        int count = 0;

        for (int slot = 0; slot < slots.length; slot++) {
            if (available[slot] != 0) {
                count++;
            }
        }

        available = new int[count + 1];
        int next = 0;

        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != 0) {
                available[next] = slots[slot];
                next++;
            }
        }

        available[count] = partId;
        slots = available;
    }

    /**
     * Remove an available part chosen from the tray.
     *
     * The slots keep the old available array with a zero in its place.
     * The available list is rebuilt without that zero.
     */
    void take(int index) {
        available[index] = 0;
        slots = available;
        int count = 0;

        for (int slot = 0; slot < slots.length; slot++) {
            if (available[slot] != 0) {
                count++;
            }
        }

        available = new int[count];
        int next = 0;

        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != 0) {
                available[next] = slots[slot];
                next++;
            }
        }
    }

    /**
     * Clear the save's twenty slots and write the current slot array.
     *
     * A slot array longer than twenty entries makes the save throw.
     */
    void save(SaveData save) {
        for (int slot = 0; slot < 20; slot++) {
            save.getStoreroom().setPart(slot, 0);
        }

        for (int slot = 0; slot < slots.length; slot++) {
            save.getStoreroom().setPart(slot, slots[slot]);
        }
    }
}
