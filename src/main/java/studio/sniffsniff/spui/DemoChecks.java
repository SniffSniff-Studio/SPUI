package studio.sniffsniff.spui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.input.*;
import static studio.sniffsniff.spui.Ui.*;

final class DemoChecks {
    static void verify() {
        Ui ui=new Ui(new ScrollContainer());
        Switch light=new Switch("Light",false,v->ui.theme=v?Theme.LIGHT:Theme.DARK);
        TextBox box=new TextBox("",s->{});
        Slider slider=new Slider(0,v->{});
        Dropdown menu=new Dropdown(List.of("A","B"),0,i->{});
        ui.root.add(light).add(box).add(slider).add(menu).add(new Spacer(300));
        SpScreen screen=new SpScreen("Test",ui);
        screen.init(250,160);
        MouseButtonInfo left=new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0);
        MouseButtonEvent click=new MouseButtonEvent(8,8,left);
        int[] presses = {0};
        var panel = new Layout.PanelScreen(net.minecraft.network.chat.Component.literal("Input test")) {
            @Override protected void build(Layout.Flow root) {
                root.child(new Layout.Action(net.minecraft.network.chat.Component.literal("Test"),
                        action -> presses[0]++).horizontalSizing(Layout.Sizing.fill(100)));
            }
        };
        panel.init(250,160);
        panel.mouseClicked(new MouseButtonEvent(8,8,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0)),false);
        if(presses[0]!=0) throw new AssertionError("secondary click activated action");
        panel.mouseClicked(click,false);
        panel.mouseReleased(click);
        if(presses[0]!=1) throw new AssertionError("primary click");
        panel.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));
        if(presses[0]!=2) throw new AssertionError("keyboard activation");
        if(!screen.mouseClicked(click,false) || !screen.mouseReleased(click) || ui.theme!=Theme.LIGHT)
            throw new AssertionError("switch");
        screen.keyPressed(new KeyEvent(InputConstants.KEY_TAB,0,0));
        screen.charTyped(new CharacterEvent('Я'));
        if(!box.value().equals("Я")) throw new AssertionError("input");
        screen.mouseClicked(new MouseButtonEvent(10,slider.y+5,left),false);
        MouseButtonEvent end=new MouseButtonEvent(260,slider.y+5,left);
        screen.mouseDragged(end,250,0);
        screen.mouseReleased(end);
        if(slider.value!=1) throw new AssertionError("slider");
        for(int key:new int[]{InputConstants.KEY_TAB,InputConstants.KEY_RETURN,InputConstants.KEY_DOWN,InputConstants.KEY_RETURN}) screen.keyPressed(new KeyEvent(key,0,0));
        if(menu.index()!=1 || !screen.mouseScrolled(20,30,0,-1)) throw new AssertionError("dropdown/scroll");
        screen.resize(320,220);
        screen.removed();
        if (menu.focused || slider.pressed) throw new AssertionError("focus after closing");
        screen.init(320,220);
        if(box.w!=315 || !box.value().equals("Я")) throw new AssertionError("resize");
    }

}
