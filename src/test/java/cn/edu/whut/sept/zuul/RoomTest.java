package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 验证房间的有向连接及面向玩家的描述。 */
class RoomTest {
    @Test
    void newRoomHasNoExits() {
        Room room = new Room("in a hall");

        assertEquals("in a hall", room.getShortDescription());
        assertEquals(List.of("You are in a hall.", "Exits:"), room.getLongDescription().lines().toList());
        assertNull(room.getExit("north"));
    }

    @Test
    void addingAnExitDoesNotCreateTheReverseExit() {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        lab.setExit("east", office);

        assertSame(office, lab.getExit("east"));
        assertNull(office.getExit("west"));
    }

    @Test
    void settingTheSameDirectionReplacesOnlyThatDestination() {
        Room start = new Room("outside");
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        start.setExit("east", lab);
        start.setExit("south", lab);
        start.setExit("east", office);

        assertSame(office, start.getExit("east"));
        assertSame(lab, start.getExit("south"));
        // 出口来自 HashMap，迭代顺序不属于房间的对外约定。
        String exits = start.getLongDescription().lines().toList().get(1);
        assertEquals(Set.of("Exits:", "east", "south"), Set.of(exits.split("\\s+")));
    }
}
