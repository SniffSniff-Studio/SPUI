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
        Group root=column(row(b,text),sw,slider,list,new Spacer(200)).scroll();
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
        System.out.println("SPUI interaction and layout checks passed");
    }
}
