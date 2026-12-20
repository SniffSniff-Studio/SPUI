package studio.sniffsniff.spui;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.*;
import static studio.sniffsniff.spui.Ui.*;

public final class Demo implements ClientModInitializer {
    @Override public void onInitializeClient() {
        if(FabricLoader.getInstance().isDevelopmentEnvironment() && Boolean.getBoolean("spui.demo"))
            Preview.install();
    }
    private static class Preview {
        static boolean shown;
        static int frames;
        static void install() {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if(!shown && client.gui.screen() instanceof TitleScreen && client.gui.overlay()==null) {
                    shown=true;
                    client.gui.setScreen(screen());
                }
                if(Boolean.getBoolean("spui.smoke") && client.gui.screen() instanceof SpScreen && ++frames==30) {
                    verify();
                    System.out.println("SPUI client smoke checks passed");
                    client.stop();
                }
            });
        }
    }
    private static void verify() {
        Ui ui=new Ui(column().scroll());
        Switch light=new Switch("Light",false,v->ui.theme=v?Theme.LIGHT:Theme.DARK);
        TextBox box=new TextBox("",s->{});
        Slider slider=new Slider(0,v->{});
        Dropdown menu=new Dropdown(List.of("A","B"),0,i->{});
        ui.root.add(light).add(box).add(slider).add(menu).add(new Spacer(300));
        SpScreen screen=new SpScreen("Test",ui);
        screen.init(250,160);
        MouseButtonInfo left=new MouseButtonInfo(0,0);
        MouseButtonEvent click=new MouseButtonEvent(8,8,left);
        if(!screen.mouseClicked(click,false) || !screen.mouseReleased(click) || ui.theme!=Theme.LIGHT)
            throw new AssertionError("switch");
        screen.keyPressed(new KeyEvent(258,0,0));
        screen.charTyped(new CharacterEvent('Я'));
        if(!box.value().equals("Я")) throw new AssertionError("input");
        screen.mouseClicked(new MouseButtonEvent(10,slider.y+5,left),false);
        MouseButtonEvent end=new MouseButtonEvent(260,slider.y+5,left);
        screen.mouseDragged(end,250,0);
        screen.mouseReleased(end);
        if(slider.value!=1) throw new AssertionError("slider");
        for(int key:new int[]{258,257,264,257}) screen.keyPressed(new KeyEvent(key,0,0));
        if(menu.index()!=1 || !screen.mouseScrolled(20,30,0,-1)) throw new AssertionError("dropdown/scroll");
        screen.resize(320,220);
        if(box.w!=315 || !box.value().equals("Я")) throw new AssertionError("resize");
    }
    public static SpScreen screen() {
        Group page=column().spacing(12,6).scroll().align(Align.CENTER);
        Ui ui=new Ui(page);
        Label status=new Label("Ready");
        ProgressBar progress=new ProgressBar(.65);
        Group card=column(
            new CustomComponent((g,n)->{
                g.box(n.x,n.y,n.w,n.h,6,0xff207975,0xff244168);
                g.text("SPUI    /    Studio controls",n.x+10,n.y+9,0xffffffff);
            }).size(0,28),
            new Label("Display name"),
            new TextBox("SniffSniff",s->status.value=s),
            row(new Checkbox("Hints",true,v->status.value="Hints: "+v),
                new Switch("Light",false,v->ui.theme=v?Theme.LIGHT:Theme.DARK)),
            new Divider(), new Label("Intensity"),
            new Slider(.65,v->progress.value=v), progress,
            new Dropdown(List.of("Compact","Comfortable","Wide"),1,i->status.value="Preset "+(i+1)),
            status,
            grid(2,new Button("Apply",()->status.value="Applied"),
                new Button("Done",()->net.minecraft.client.Minecraft.getInstance().gui.setScreen(null)))
        ).spacing(12,5).panel();
        page.add(card.size(300,0));
        return new SpScreen("SPUI",ui);
    }
}
