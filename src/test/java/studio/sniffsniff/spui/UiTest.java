package studio.sniffsniff.spui;

import java.util.List;
import static studio.sniffsniff.spui.Ui.*;

public class UiTest {
    static void click(Ui ui,Node n) {
        assert ui.down(n.x+2,n.y+2);
        assert ui.up(n.x+2,n.y+2);
    }
    public static void main(String[] args) {
        int[] calls={0};
        Button b=new Button("Go",()->calls[0]++);
        TextBox text=new TextBox("",s->{});
        Switch sw=new Switch("On",false,v->{});
        Slider slider=new Slider(0,v->{});
        Dropdown list=new Dropdown(List.of("a","b"),0,i->{});
        Group root=new ScrollContainer(row(b,text),sw,slider,list,new Spacer(200));
        Ui ui=new Ui(root);
        ui.resize(240,150);
        assert b.w==115 && text.x==119;
        click(ui,b);
        assert calls[0]==1;
        ui.down(3,3); ui.up(241,3);
        assert calls[0]==1;
        assert ui.key(258,false);
        assert text.focused && ui.type(0x1f642) && ui.type('я');
        ui.key(263,false); ui.key(259,false);
        assert text.value().equals("я");
        click(ui,sw); assert sw.checked;
        ui.down(10,slider.y); ui.drag(500,500); ui.up(500,500);
        assert slider.value==1;
        click(ui,list); assert list.expanded();
        ui.key(264,false); ui.key(257,false);
        assert list.index()==1 && !list.expanded();
        assert ui.scroll(5,5,-2) && root.offset()==44;
        assert ui.down(4,1) && sw.pressed && !b.pressed;
        ui.up(4,1);
        assert !sw.checked && calls[0]==1;
        ui.resize(400,500);
        assert b.w==195 && root.offset()==0 && text.value().equals("я");
        ui.key(258,true); assert text.focused;
        Group wrap=flow(new Label("a").size(60,12),
            new Label("b").size(60,12));
        assert wrap.measure(100)==28 && wrap.measure(130)==12;
        Group grid=grid(2,new Spacer(4),new Spacer(9),new Spacer(3));
        assert grid.measure(100)==16;
        try { root.add(root); throw new AssertionError(); } catch(IllegalArgumentException expected) {}
        assert mix(0xff000000,0xffffffff,.5)==0xff808080;
        checkViewportAndStyle();
        System.out.println("SPUI interaction and layout checks passed");
    }

    private static void checkViewportAndStyle() {
        Theme ocean = Theme.builder().border(1).hover(2).pressed(3).padding(7).sliderThumb(14).build();
        Theme coral = ocean.toBuilder().foreground(42).build();
        class Badge extends Node {
            Theme seen;
            public void paint(Canvas canvas, Theme theme) { seen = theme; }
        }
        Badge badge = new Badge();
        Button last = new Button("Last", () -> {});
        ScrollContainer inner = new ScrollContainer(badge, new Spacer(100), last);
        inner.size(0, 60);
        Panel card = new Panel(inner);
        card.style(coral);
        ScrollContainer outer = new ScrollContainer(card, new Spacer(200));
        Ui ui = new Ui(outer, ocean);
        ui.resize(180, 90);
        class Recorder implements Canvas {
            int depth, boxes;
            public void clip(int x,int y,int w,int h) { depth++; }
            public void pop() { depth--; assert depth >= 0; }
            public void box(int x,int y,int w,int h,int radius,int a,int b) { boxes++; }
            public void text(String s,int x,int y,int color) {}
            public int width(String s) { return s.length(); }
            public void image(String id,int x,int y,int w,int h) {}
        }
        Recorder canvas = new Recorder();
        ui.render(canvas, 2, 2, .02);
        assert badge.seen == coral && badge.hover > 0 && badge.hover < 1;
        assert canvas.depth == 0 && canvas.boxes >= 4;
        card.style(null);
        ui.render(canvas, 2, 2, .02);
        assert badge.seen == ocean && ocean.ink() != 42;

        // A long settings list must clip work to visible rows, even after scrolling.
        ScrollContainer settings = new ScrollContainer();
        int[] paints = {0};
        for (int i = 0; i < 500; i++) {
            settings.add(new CustomComponent((g, n) -> paints[0]++));
        }
        Ui large = new Ui(settings, coral);
        large.resize(320, 180);
        for (int frame = 0; frame < 60; frame++) {
            large.scroll(10, 10, -1);
            large.render(canvas, 20, 20, 1.0 / 60);
        }
        assert paints[0] >= 60 * 6 && paints[0] <= 60 * 8 && canvas.depth == 0;
        System.out.println("500 controls / 60 scrolling frames: " + paints[0] + " visible paints");
        Ui layers = new Ui(overlay(new Button("Back", () -> { throw new AssertionError(); }),
                new Button("Front", () -> paints[0] = 0)));
        layers.resize(160, 40);
        assert layers.down(1,1) && layers.up(1,1) && paints[0] == 0;
        Ui widgets = new Ui(column(new Image("example:icon"), new Divider(), new ProgressBar(.5),
                new Checkbox("Check", false, value -> {}), new Label("Ready")));
        widgets.resize(150, 100);
        widgets.render(canvas, 1, 1, 0);
        assert canvas.depth == 0;
        assert ui.scroll(4,4,-20) && inner.offset() > 0 && outer.offset() == 0;
        assert ui.scroll(4,4,-1) && outer.offset() == 22;
        ui.scroll(4, 4, 20);
        ui.scroll(4, 4, 20);
        assert ui.key(258, false) && last.focused && last.y + last.h <= inner.y + inner.h;
        assert ui.down(last.x+1, last.y+1);
        ui.blur();
        assert !last.focused && !last.pressed && !ui.up(1,1);
        try { new Panel(badge); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
    }
}
