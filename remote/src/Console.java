package com.homestead.launcher;

import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.widget.*;

/** Wallpaper-derived tones, with a lavender palette for pre-Monet devices. */
final class Console {
    final Remote a;
    final int paper, card, ink, secondary, tone, accent, onAccent;
    final LinearLayout root, picker, controls;
    final TextView title;
    final Button share;
    final View illustration;
    final ScrollView scroll;

    int d(int n){return a.dp(n);}
    int color(int id,int fallback){return Build.VERSION.SDK_INT>=31?a.getColor(id):fallback;}
    LinearLayout column(){
        LinearLayout v=new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        return v;
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setCornerRadius(d(radius));
        bg.setColor(color);
        return bg;
    }
    TextView text(String s,int size,int color){
        TextView t=new TextView(a);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        return t;
    }
    Button key(String label,String action,int bg,int fg){
        Button v=new Button(a,null,0);
        v.setText(label);
        v.setTextSize(16);
        v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setTextColor(fg);
        v.setAllCaps(false);
        v.setGravity(Gravity.CENTER);
        v.setPadding(d(4),0,d(4),0);
        v.setMinHeight(d(52));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf((fg&0xffffff)|0x33000000),
                shape(bg,60),shape(Color.WHITE,60)));
        v.setOnClickListener(x->{
            x.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            a.press(action);
        });
        return v;
    }
    void row(LinearLayout parent, Button... buttons){
        LinearLayout line=new LinearLayout(a);
        parent.addView(line,-1,-2);
        for(Button b:buttons){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(d(4),d(4),d(4),d(4));
            line.addView(b,lp);
        }
    }
    Button plain(String s){return key(s,s,card,ink);}
    Button transport(String action,int direction){
        Button b=key("",action,direction==0?tone:card,ink);
        b.setContentDescription(direction==0?"Play or pause":action);
        b.setForeground(new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            public void draw(Canvas c){
                c.save();
                c.translate(getBounds().exactCenterX(),getBounds().exactCenterY());
                float scale=d(24)/24f;
                c.scale(direction<0?-scale:scale,scale);
                p.setColor(ink);
                Path triangle=new Path();
                triangle.moveTo(-11,-8);triangle.lineTo(0,0);triangle.lineTo(-11,8);triangle.close();
                c.drawPath(triangle,p);
                if(direction==0){
                    c.drawRoundRect(2,-8,5,8,1,1,p);
                    c.drawRoundRect(8,-8,11,8,1,1,p);
                }else{
                    c.translate(11,0);
                    c.drawPath(triangle,p);
                }
                c.restore();
            }
            public int getOpacity(){return PixelFormat.TRANSLUCENT;}
            public void setAlpha(int alpha){p.setAlpha(alpha);}
            public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        });
        return b;
    }
    void pad(){
        int diameter=Math.min(244,Math.max(200,a.getResources().getConfiguration().screenHeightDp/3));
        FrameLayout disc=new FrameLayout(a);
        disc.setBackground(shape(tone,150));
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(d(diameter),d(diameter));
        size.setMargins(0,d(8),0,d(12));
        controls.addView(disc,size);
        String[] events={"▲","▶","▼","◀"};
        String[] names={"Up","Right","Down","Left"};
        int[] anchors={Gravity.TOP|Gravity.CENTER_HORIZONTAL,Gravity.END|Gravity.CENTER_VERTICAL,
                Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,Gravity.START|Gravity.CENTER_VERTICAL};
        disc.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        int edge=(diameter-84)/2;
        for(int i=0;i<4;i++){
            Button b=key("",events[i],Color.TRANSPARENT,ink);
            b.setContentDescription(names[i]);
            b.setForeground(new Chevron(ink,d(7),i));
            boolean vertical=i%2==0;
            disc.addView(b,new FrameLayout.LayoutParams(d(vertical?108:edge),d(vertical?edge:92),anchors[i]));
        }
        Button ok=key("OK","OK",accent,onAccent);
        ok.setTextSize(21);
        disc.addView(ok,new FrameLayout.LayoutParams(d(84),d(84),Gravity.CENTER));
    }
    static final class Chevron extends Drawable {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int r,turn;
        Chevron(int c,int radius,int rotation){
            r=radius; turn=rotation;
            p.setColor(c); p.setStrokeWidth(r*.39f); p.setStrokeCap(Paint.Cap.ROUND);
        }
        public void draw(Canvas c){
            c.save(); c.translate(getBounds().exactCenterX(),getBounds().exactCenterY());
            c.rotate(turn*90);
            c.drawLine(-r,r/2f,0,-r/2f,p);
            c.drawLine(0,-r/2f,r,r/2f,p);
            c.restore();
        }
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        public void setAlpha(int alpha){p.setAlpha(alpha);}
        public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    }

    Console(Remote activity){
        a=activity;
        boolean night=(a.getResources().getConfiguration().uiMode&48)==32;
        paper=night?color(android.R.color.system_neutral1_900,0xff17151e):color(android.R.color.system_neutral1_50,0xfff6f3fc);
        card=night?color(android.R.color.system_neutral2_800,0xff322f40):0xffffffff;
        ink=night?0xfffaf8ff:0xff211d2a;
        secondary=night?0xffcac5d3:0xff575361;
        tone=night?color(android.R.color.system_accent1_800,0xff493967):color(android.R.color.system_accent1_100,0xffe8ddff);
        accent=night?color(android.R.color.system_accent1_200,0xffcab4ff):color(android.R.color.system_accent1_600,0xff67509c);
        onAccent=night?0xff15131b:Color.WHITE;
        Window w=a.getWindow();
        w.setStatusBarColor(paper);
        w.setNavigationBarColor(paper);
        if(!night)w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                (Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        scroll=new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(paper);
        if(Build.VERSION.SDK_INT>=30){
            w.setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((v,i)->{
                android.graphics.Insets s=i.getInsets(WindowInsets.Type.systemBars()|
                    WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(s.left,s.top,s.right,s.bottom);return i;
            });
        }
        root=column();
        int gutter=d(Math.max(14,(a.getResources().getConfiguration().screenWidthDp-420)/2));
        root.setPadding(gutter,d(12),gutter,d(12));
        scroll.addView(root);
        a.setContentView(scroll);
        LinearLayout header=column();
        header.setGravity(Gravity.CENTER);
        root.addView(header,new LinearLayout.LayoutParams(-1,-2,1));
        TextView brand=text("R E L A Y",12,accent);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        illustration=new View(a){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas c){
                c.translate(getWidth()/2f,getHeight()/2f);
                float scale=d(100)/100f;
                c.scale(scale,scale);
                p.setColor(tone);
                c.drawCircle(0,0,54,p);
                p.setColor(accent);
                c.drawRoundRect(-40,-27,40,24,9,9,p);
                c.drawRoundRect(-17,28,17,32,2,2,p);
                p.setColor(onAccent);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3);
                for(int r=10;r<=22;r+=6)c.drawArc(-27-r,13-r,-27+r,13+r,270,90,false,p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(-27,13,3,p);
            }
        };
        header.addView(illustration,d(116),d(134));
        header.addView(brand);
        title=text("TV remote",36,ink);
        title.setLetterSpacing(-.035f);
        header.addView(title);
        a.status=text("Enable ADB debugging on your Fire TV",14,secondary);
        a.status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.status.setPadding(d(8),d(4),d(8),d(16));
        header.addView(a.status);
        picker=column();
        controls=column();
        root.addView(picker,-1,-2);
        root.addView(controls,-1,-2);
        picker.setBackground(shape(card,32));
        picker.setPadding(d(12),d(24),d(12),d(12));
        a.heading=text("",18,ink);
        picker.addView(a.heading);
        a.devices=column();
        a.devices.setPadding(0,d(12),0,d(12));
        picker.addView(a.devices,-1,-2);
        a.ip=new EditText(a);
        a.ip.setHint("Fire TV IPv4 address");
        a.ip.setHintTextColor(secondary);
        a.ip.setTextColor(ink);
        a.ip.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        a.ip.setText(a.getPreferences(0).getString("ip",""));
        a.ip.setVisibility(View.GONE);
        picker.addView(a.ip,-1,-2);
        row(picker,key("Refresh","Refresh",tone,ink),key("Manual","Manual",tone,ink));
        row(picker,key("Connect","Connect",accent,onAccent));
        row(picker,plain("Updates"));
        row(controls,plain("Vol −"),plain("Mute"),plain("Vol +"));
        row(controls,transport("Rewind",-1),transport("Play / II",0),transport("Forward",1));
        pad();
        row(controls,plain("Back"),key("Home","Home",tone,ink),plain("Menu"));
        share=key("Mirror","Share",accent,onAccent);
        row(controls,plain("TVs"),share,plain("More"));
        choose(true);
    }
    void choose(boolean open){
        illustration.setVisibility(open?View.VISIBLE:View.GONE);
        controls.setVisibility(open?View.GONE:View.VISIBLE);
        picker.setVisibility(open?View.VISIBLE:View.GONE);
        title.setText(open?"TV remote":"Fire TV");
        View current=open?picker:controls;
        current.setAlpha(.6f);
        current.animate().alpha(1f).setDuration(170).start();
        scroll.post(()->scroll.scrollTo(0,root.getHeight()));
    }
}
