//Please don't replace listeners with lambda!
//
//Based on LGL Mod Menu by LGLTeam and contributors (https://github.com/LGLTeam/Android-Mod-Menu), GPL-3.0
//Modified by rodrigoGGmods in December 2026. See CHANGELOG.md

package com.android.support;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Service;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS;
import static android.widget.RelativeLayout.ALIGN_PARENT_LEFT;
import static android.widget.RelativeLayout.ALIGN_PARENT_RIGHT;

public class Menu {
    //********** Here you can easly change the menu appearance **********//
    public static final String TAG = "Mod_Menu"; //Tag for logcat

    //Accent color of each theme, in the same order as the "Theme" list in SettingsList (Menu.cpp)
    static final int[] THEMES = {
            Color.parseColor("#4FC3F7"), //Cyan
            Color.parseColor("#66E08A"), //Green
            Color.parseColor("#B79CFF"), //Purple
            Color.parseColor("#FF7B7B"), //Red
            Color.parseColor("#FFC857"), //Gold
    };
    int ACCENT_COLOR = THEMES[0];

    int TEXT_COLOR_2 = Color.parseColor("#F2F5F7");
    int BTN_COLOR = Color.parseColor("#24313B");
    int MENU_BG_COLOR = Color.parseColor("#F2151C22"); //#AARRGGBB
    int MENU_FEATURE_BG_COLOR = Color.parseColor("#66000000"); //#AARRGGBB
    int MENU_WIDTH = 290;
    int MENU_HEIGHT = 210;
    int POS_X = 0;
    int POS_Y = 100;

    int MENU_CORNER = 12; //dp
    int BTN_CORNER = 6; //dp
    int ICON_SIZE = 45; //Change both width and height of image
    int ICON_ALPHA = 70; //Opacity in percent. The user can change it in the settings
    int ToggleOFF = Color.parseColor("#78868F");
    int BtnON = Color.parseColor("#1B5E20");
    int BtnOFF = Color.parseColor("#7F1D1D");
    int CategoryBG = Color.parseColor("#2F3D4C");
    int CollapseColor = Color.parseColor("#26343D");
    int CollapseSubColor = Color.parseColor("#331F2B34");
    //********************************************************************//

    //Settings of the menu. The same numbers are used in SettingsList (Menu.cpp)
    static final int SAVE_PREFS = -1, AUTO_SIZE = -3, THEME = -4, OPACITY = -5, CLOSE_SETTINGS = -6,
            RESET = -7, FORCE_LOAD = -100;
    private static final String KEY_X = "menu_x", KEY_Y = "menu_y";

    RelativeLayout mCollapsed, mRootContainer;
    LinearLayout mExpanded, mods, mSettings, mCollapse;
    LinearLayout.LayoutParams scrlLLExpanded, scrlLL;
    WindowManager mWindowManager;
    WindowManager.LayoutParams vmParams;
    FrameLayout rootFrame;
    ScrollView scrollView;
    boolean stopChecking, iconHidden, featuresLoaded, destroyed;
    Context getContext;

    private final Handler handler = new Handler(Looper.getMainLooper());
    //Repaint the views which use the accent color when the theme is changed
    private final List<Runnable> themed = new ArrayList<>();
    private int themedFixed; //How many of them don't belong to the feature list

    //initialize methods from the native library
    native void Init(Context context, TextView title, TextView subTitle);

    native String Icon();

    native String IconWebViewData();

    native String[] GetFeatureList();

    native String[] SettingsList();

    native boolean IsGameLibLoaded();

    //Here we write the code for our Menu
    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    @SuppressLint("ClickableViewAccessibility")
    public Menu(Context context) {
        getContext = context;
        Preferences.context = context;

        // Global markup
        rootFrame = new FrameLayout(context) {
            @Override
            protected void onConfigurationChanged(Configuration newConfig) {
                super.onConfigurationChanged(newConfig);
                keepOnScreen(); //The screen was rotated
            }

            @Override
            protected void onSizeChanged(int w, int h, int oldw, int oldh) {
                super.onSizeChanged(w, h, oldw, oldh);
                keepOnScreen(); //The menu was opened close to a border
            }
        };
        View.OnTouchListener touchListener = onTouchListener();
        rootFrame.setOnTouchListener(touchListener);
        mRootContainer = new RelativeLayout(context); // Markup on which two markups of the icon and the menu itself will be placed
        mCollapsed = new RelativeLayout(context); // Markup of the icon (when the menu is minimized)

        //********** The box of the mod menu **********
        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        int shortSide = Math.min(screen.widthPixels, screen.heightPixels);
        mExpanded = new LinearLayout(context); // Menu markup (when the menu is expanded)
        mExpanded.setVisibility(View.GONE);
        mExpanded.setOrientation(LinearLayout.VERTICAL);
        mExpanded.setLayoutParams(new RelativeLayout.LayoutParams(Math.min(dp(MENU_WIDTH), shortSide), WRAP_CONTENT));
        mExpanded.setClipToOutline(true); //So the content respects the rounded corners

        //********** Settings icon **********
        final TextView settings = new TextView(context); //Android 5 can't show ⚙, instead show other icon instead
        settings.setText(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? "⚙" : "\uD83D\uDD27");
        settings.setTypeface(Typeface.DEFAULT_BOLD);
        settings.setTextSize(22.0f);
        settings.setPadding(dp(8), 0, dp(4), 0);
        settings.setContentDescription(Lang.t("Settings"));
        RelativeLayout.LayoutParams rlsettings = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlsettings.addRule(ALIGN_PARENT_RIGHT);
        rlsettings.addRule(RelativeLayout.CENTER_VERTICAL);
        settings.setLayoutParams(rlsettings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings(mSettings.getParent() == null);
            }
        });

        //********** Title **********
        RelativeLayout titleText = new RelativeLayout(context);
        titleText.setPadding(dp(8), dp(6), dp(6), dp(2));

        final TextView title = new TextView(context);
        title.setTextSize(18.0f);
        title.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams rl = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rl.addRule(RelativeLayout.CENTER_IN_PARENT);
        title.setLayoutParams(rl);

        //********** Sub title **********
        TextView subTitle = new TextView(context);
        subTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        subTitle.setMarqueeRepeatLimit(-1);
        subTitle.setSingleLine(true);
        subTitle.setSelected(true);
        subTitle.setTextColor(Color.LTGRAY);
        subTitle.setTextSize(10.0f);
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setPadding(dp(8), 0, dp(8), dp(5));

        //********** Mod menu feature list **********
        scrollView = new ScrollView(context);
        scrollView.setBackgroundColor(MENU_FEATURE_BG_COLOR);
        //Auto size. To set size manually, change the width and height example 500, 500
        scrlLL = new LinearLayout.LayoutParams(MATCH_PARENT, Math.min(dp(MENU_HEIGHT), shortSide * 3 / 5));
        scrlLLExpanded = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1.0f);
        mods = new LinearLayout(context);
        mods.setOrientation(LinearLayout.VERTICAL);

        //********** RelativeLayout for buttons **********
        RelativeLayout relativeLayout = new RelativeLayout(context);
        relativeLayout.setPadding(dp(4), 0, dp(4), 0);

        //**********  Hide/Kill button **********
        final Button hideBtn = bottomButton(Lang.t("HIDE"), ALIGN_PARENT_LEFT);
        hideBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                iconHidden = true;
                setExpanded(false);
                toast(Lang.t("Icon hidden. Tap where it was to open the menu"));
            }
        });
        hideBtn.setContentDescription(Lang.t("HIDE") + ". " + Lang.t("Hold to close the menu"));
        hideBtn.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View view) {
                toast(Lang.t("Menu closed"));
                onDestroy();
                if (getContext instanceof Service) ((Service) getContext).stopSelf();
                return true;
            }
        });

        //********** Close button **********
        final Button closeBtn = bottomButton(Lang.t("MINIMIZE"), ALIGN_PARENT_RIGHT);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                iconHidden = false;
                setExpanded(false);
            }
        });

        addThemed(new Runnable() {
            @Override
            public void run() {
                GradientDrawable body = rounded(MENU_BG_COLOR, MENU_CORNER);
                body.setStroke(dp(1), ACCENT_COLOR);
                mExpanded.setBackground(body);
                title.setTextColor(ACCENT_COLOR);
                settings.setTextColor(ACCENT_COLOR);
                hideBtn.setTextColor(ACCENT_COLOR);
                closeBtn.setTextColor(ACCENT_COLOR);
            }
        });

        //********** Adding view components **********
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        View icon = createIcon();
        icon.setOnTouchListener(touchListener);
        mCollapsed.addView(icon);
        titleText.addView(title);
        titleText.addView(settings);
        mExpanded.addView(titleText);
        mExpanded.addView(subTitle);
        scrollView.addView(mods);
        mExpanded.addView(scrollView);
        relativeLayout.addView(hideBtn);
        relativeLayout.addView(closeBtn);
        mExpanded.addView(relativeLayout);

        //********** Settings **********
        mSettings = new LinearLayout(context);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        featureList(SettingsList(), mSettings, true); //It also loads the saved settings
        themedFixed = themed.size();
        scrollView.setLayoutParams(Preferences.isExpanded ? scrlLLExpanded : scrlLL);
        updateIconAlpha();

        Init(context, title, subTitle);
    }

    private View createIcon() {
        View icon;
        String webData = IconWebViewData();
        if (webData != null) {
            //********** The icon in Webview to open mod menu **********
            WebView wView = new WebView(getContext);
            wView.loadData("<html>" +
                    "<head></head>" +
                    "<body style=\"margin: 0; padding: 0\">" +
                    "<img src=\"" + webData + "\" width=\"" + ICON_SIZE + "\" height=\"" + ICON_SIZE + "\" >" +
                    "</body>" +
                    "</html>", "text/html", "utf-8");
            wView.setBackgroundColor(Color.TRANSPARENT);
            wView.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
            icon = wView;
        } else {
            //********** The icon to open mod menu **********
            ImageView image = new ImageView(getContext);
            image.setScaleType(ImageView.ScaleType.FIT_XY);
            byte[] decode = Base64.decode(Icon(), 0);
            image.setImageBitmap(BitmapFactory.decodeByteArray(decode, 0, decode.length));
            icon = image;
        }
        icon.setLayoutParams(new RelativeLayout.LayoutParams(dp(ICON_SIZE), dp(ICON_SIZE)));
        return icon;
    }

    private Button bottomButton(String text, int side) {
        RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(WRAP_CONTENT, dp(40));
        params.addRule(side);
        Button button = new Button(getContext);
        button.setLayoutParams(params);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setText(text);
        button.setTextSize(13);
        return button;
    }

    private void showSettings(boolean show) {
        scrollView.removeAllViews();
        scrollView.addView(show ? mSettings : mods);
        scrollView.scrollTo(0, 0);
    }

    private void setExpanded(boolean expanded) {
        mCollapsed.setVisibility(expanded ? View.GONE : View.VISIBLE);
        mExpanded.setVisibility(expanded ? View.VISIBLE : View.GONE);
        updateIconAlpha();
    }

    private void updateIconAlpha() {
        mCollapsed.setAlpha(iconHidden ? 0f : ICON_ALPHA / 100f);
    }

    public void ShowMenu() {
        rootFrame.addView(mRootContainer);

        handler.postDelayed(new Runnable() {
            boolean viewLoaded = false;

            @Override
            public void run() {
                //If the save preferences is enabled, it will check if game lib is loaded before starting menu
                //Comment the if-else code out except startService if you want to run the app and test preferences
                if (Preferences.loadPref && !IsGameLibLoaded() && !stopChecking) {
                    if (!viewLoaded) {
                        Category(mods, Lang.t("Saved preferences are enabled. Waiting for the game library to load...\n\nIf you force the menu to load, mods may not apply instantly and you may need to activate them again"));
                        Button(mods, FORCE_LOAD, Lang.t("Force load menu"));
                        viewLoaded = true;
                    }
                    handler.postDelayed(this, 600);
                } else {
                    featuresLoaded = true;
                    loadFeatures();
                }
            }
        }, 500);
    }

    private void loadFeatures() {
        mods.removeAllViews();
        themed.subList(themedFixed, themed.size()).clear();
        featureList(GetFeatureList(), mods, false);
    }

    private void resetFeatures() {
        Preferences.with(getContext).clearFeatures();
        if (!featuresLoaded) return; //They will be loaded with the defaults later
        Preferences.applyDefaults = true;
        try {
            loadFeatures();
        } finally {
            Preferences.applyDefaults = false;
        }
    }

    public void SetWindowManagerWindowService() {
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        vmParams = new WindowManager.LayoutParams(
                WRAP_CONTENT,
                WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | FLAG_TRANSLUCENT_STATUS,
                PixelFormat.TRANSLUCENT);
        mWindowManager = (WindowManager) getContext.getSystemService(Context.WINDOW_SERVICE);
        addWindow();
    }

    public void SetWindowManagerActivity() {
        vmParams = new WindowManager.LayoutParams(
                WRAP_CONTENT,
                WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                        WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                PixelFormat.TRANSPARENT
        );
        mWindowManager = ((Activity) getContext).getWindowManager();
        addWindow();
    }

    private void addWindow() {
        Preferences prefs = Preferences.with(getContext);
        vmParams.gravity = Gravity.TOP | Gravity.LEFT;
        vmParams.x = prefs.readInt(KEY_X, POS_X);
        vmParams.y = prefs.readInt(KEY_Y, POS_Y);
        mWindowManager.addView(rootFrame, vmParams);
    }

    //Never let the icon or the menu get lost outside of the screen
    private void keepOnScreen() {
        rootFrame.post(new Runnable() {
            @Override
            public void run() {
                if (!destroyed && rootFrame.isAttachedToWindow()) moveTo(vmParams.x, vmParams.y);
            }
        });
    }

    private void moveTo(int x, int y) {
        DisplayMetrics screen = getContext.getResources().getDisplayMetrics();
        x = Math.max(0, Math.min(x, screen.widthPixels - rootFrame.getWidth()));
        y = Math.max(0, Math.min(y, screen.heightPixels - rootFrame.getHeight()));
        if (x == vmParams.x && y == vmParams.y) return;
        vmParams.x = x;
        vmParams.y = y;
        mWindowManager.updateViewLayout(rootFrame, vmParams);
    }

    private View.OnTouchListener onTouchListener() {
        final int touchSlop = ViewConfiguration.get(getContext).getScaledTouchSlop();
        return new View.OnTouchListener() {
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;
            private boolean dragging;

            @SuppressLint("ClickableViewAccessibility")
            public boolean onTouch(View view, MotionEvent motionEvent) {
                float diffX = motionEvent.getRawX() - initialTouchX;
                float diffY = motionEvent.getRawY() - initialTouchY;
                switch (motionEvent.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = vmParams.x;
                        initialY = vmParams.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        //Sometimes the finger moves a little while clicking, so ignore small moves
                        if (!dragging && Math.hypot(diffX, diffY) > touchSlop) {
                            dragging = true;
                            mExpanded.setAlpha(0.6f);
                        }
                        if (dragging) moveTo(initialX + (int) diffX, initialY + (int) diffY);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        mExpanded.setAlpha(1f);
                        if (dragging) {
                            Preferences.with(getContext).writeInt(KEY_X, vmParams.x);
                            Preferences.with(getContext).writeInt(KEY_Y, vmParams.y);
                        } else if (motionEvent.getActionMasked() == MotionEvent.ACTION_UP && isViewCollapsed()) {
                            iconHidden = false;
                            setExpanded(true);
                        }
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    private void featureList(String[] listFT, LinearLayout linearLayout, boolean isSettings) {
        int featNum, subFeat = 0;
        LinearLayout llBak = linearLayout;
        mCollapse = null;

        for (int i = 0; i < listFT.length; i++) {
            boolean switchedOn = false;
            String feature = listFT[i];
            //A mistake in one feature must not prevent the others from working
            try {
                if (feature.contains("_True")) {
                    switchedOn = true;
                    feature = feature.replaceFirst("_True", "");
                }

                linearLayout = llBak;
                if (feature.contains("CollapseAdd_")) {
                    if (mCollapse != null) linearLayout = mCollapse;
                    feature = feature.replaceFirst("CollapseAdd_", "");
                }
                String[] str = feature.split("_");

                //Assign feature number
                if (str[0].matches("-?[0-9]+")) {
                    featNum = Integer.parseInt(str[0]);
                    feature = feature.replaceFirst(str[0] + "_", "");
                    subFeat++;
                } else {
                    //Subtract feature number. We don't want to count ButtonLink, Category, RichTextView and RichWebView
                    featNum = i - subFeat;
                }
                String[] strSplit = feature.split("_");
                if (isSettings) {
                    for (int j = 1; j < strSplit.length; j++) strSplit[j] = Lang.t(strSplit[j]);
                }
                switch (strSplit[0]) {
                    case "Toggle":
                        Switch(linearLayout, featNum, strSplit[1], switchedOn);
                        break;
                    case "SeekBar":
                        SeekBar(linearLayout, featNum, strSplit[1], Integer.parseInt(strSplit[2]), Integer.parseInt(strSplit[3]));
                        break;
                    case "Button":
                        Button(linearLayout, featNum, strSplit[1]);
                        break;
                    case "ButtonOnOff":
                        ButtonOnOff(linearLayout, featNum, strSplit[1], switchedOn);
                        break;
                    case "Spinner":
                        Spinner(linearLayout, featNum, strSplit[1], strSplit[2]);
                        break;
                    case "InputText":
                        InputText(linearLayout, featNum, strSplit[1]);
                        break;
                    case "InputValue":
                        if (strSplit.length == 3)
                            InputNum(linearLayout, featNum, strSplit[2], Integer.parseInt(strSplit[1]), false);
                        else
                            InputNum(linearLayout, featNum, strSplit[1], 0, false);
                        break;
                    case "InputLValue":
                        if (strSplit.length == 3)
                            InputNum(linearLayout, featNum, strSplit[2], Long.parseLong(strSplit[1]), true);
                        else
                            InputNum(linearLayout, featNum, strSplit[1], 0, true);
                        break;
                    case "CheckBox":
                        CheckBox(linearLayout, featNum, strSplit[1], switchedOn);
                        break;
                    case "RadioButton":
                        RadioButton(linearLayout, featNum, strSplit[1], strSplit[2]);
                        break;
                    case "Collapse":
                        subFeat++;
                        Collapse(linearLayout, strSplit[1], switchedOn);
                        break;
                    case "ButtonLink":
                        subFeat++;
                        //The link itself may have underscores
                        ButtonLink(linearLayout, strSplit[1], feature.split("_", 3)[2]);
                        break;
                    case "Category":
                        subFeat++;
                        Category(linearLayout, strSplit[1]);
                        break;
                    case "RichTextView":
                        subFeat++;
                        TextView(linearLayout, feature.split("_", 2)[1]);
                        break;
                    case "RichWebView":
                        subFeat++;
                        WebTextView(linearLayout, feature.split("_", 2)[1]);
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown type " + strSplit[0]);
                }
            } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
                Log.e(TAG, "Invalid feature: " + listFT[i], e);
                TextView(linearLayout, "<font color='#FF7B7B'>" + Lang.t("Invalid feature: ")
                        + TextUtils.htmlEncode(listFT[i]) + "</font>");
            }
        }
    }

    private void Switch(LinearLayout linLayout, final int featNum, final String featName, boolean swiOn) {
        final Switch switchR = new Switch(getContext);
        addThemed(new Runnable() {
            @Override
            public void run() {
                ColorStateList states = new ColorStateList(
                        new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                        new int[]{ACCENT_COLOR, ToggleOFF});
                switchR.setThumbTintList(states);
                switchR.setTrackTintList(states);
            }
        });
        switchR.setText(featName);
        switchR.setTextColor(TEXT_COLOR_2);
        switchR.setPadding(dp(8), dp(6), dp(6), dp(6));
        switchR.setChecked(Preferences.loadPrefBool(featName, featNum, swiOn));
        switchR.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton compoundButton, boolean bool) {
                Preferences.changeFeatureBool(featName, featNum, bool);
                switch (featNum) {
                    case SAVE_PREFS:
                        if (!bool) Preferences.with(getContext).clearFeatures(); //Clear preferences if switched off
                        break;
                    case AUTO_SIZE:
                        Preferences.isExpanded = bool;
                        scrollView.setLayoutParams(bool ? scrlLLExpanded : scrlLL);
                        break;
                }
            }
        });

        linLayout.addView(switchR);
    }

    private void SeekBar(LinearLayout linLayout, final int featNum, final String featName, final int min, final int max) {
        int defaultValue = featNum == OPACITY ? ICON_ALPHA : min;
        final int loaded = Math.max(min, Math.min(max, Preferences.loadPrefInt(featName, featNum, defaultValue)));
        if (featNum == OPACITY) ICON_ALPHA = loaded;

        LinearLayout linearLayout = new LinearLayout(getContext);
        linearLayout.setPadding(dp(8), dp(5), dp(4), dp(5));
        linearLayout.setOrientation(LinearLayout.VERTICAL);

        final TextView textView = new TextView(getContext);
        textView.setTextColor(TEXT_COLOR_2);
        showValue(textView, featName, String.valueOf(loaded));

        //SeekBar only supports a minimum value since Android 8, so it goes from 0 to (max - min) instead
        final SeekBar seekBar = new SeekBar(getContext);
        seekBar.setLayoutParams(new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        seekBar.setMax(max - min);
        seekBar.setProgress(loaded - min);
        addThemed(new Runnable() {
            @Override
            public void run() {
                seekBar.setThumbTintList(ColorStateList.valueOf(ACCENT_COLOR));
                seekBar.setProgressTintList(ColorStateList.valueOf(ACCENT_COLOR));
            }
        });
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                int value = min + i;
                if (featNum == OPACITY) {
                    ICON_ALPHA = value;
                    updateIconAlpha();
                }
                Preferences.changeFeatureInt(featName, featNum, value);
                showValue(textView, featName, String.valueOf(value));
            }
        });

        //Buttons for precise values, hard to pick with the finger on long ranges
        LinearLayout row = new LinearLayout(getContext);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(stepButton("−", seekBar, -1));
        row.addView(seekBar);
        row.addView(stepButton("+", seekBar, 1));

        linearLayout.addView(textView);
        linearLayout.addView(row);
        linLayout.addView(linearLayout);
    }

    private TextView stepButton(String text, final SeekBar seekBar, final int step) {
        final TextView button = new TextView(getContext);
        button.setText(text);
        button.setTextSize(20);
        button.setGravity(Gravity.CENTER);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        button.setBackground(buttonBackground(BTN_COLOR));
        button.setTextColor(TEXT_COLOR_2);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seekBar.setProgress(seekBar.getProgress() + step);
            }
        });
        return button;
    }

    private void Button(LinearLayout linLayout, final int featNum, final String featName) {
        Button button = newButton();
        button.setText(Html.fromHtml(featName));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                switch (featNum) {
                    case CLOSE_SETTINGS:
                        showSettings(false);
                        break;
                    case RESET:
                        DialogHelper.show(getContext, DialogHelper.builder(getContext)
                                .setMessage(Lang.t("Reset all features to their defaults?"))
                                .setNegativeButton(Lang.t("Cancel"), null)
                                .setPositiveButton(Lang.t("OK"), new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        resetFeatures();
                                    }
                                }).create());
                        break;
                    case FORCE_LOAD:
                        stopChecking = true;
                        break;
                    default:
                        Preferences.changeFeatureInt(featName, featNum, 0);
                }
            }
        });
        linLayout.addView(button);
    }

    private void ButtonLink(LinearLayout linLayout, final String featName, final String url) {
        Button button = newButton();
        button.setText(Html.fromHtml(featName));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                DialogHelper.openUrlSafely(getContext, url);
            }
        });
        linLayout.addView(button);
    }

    private void ButtonOnOff(LinearLayout linLayout, final int featNum, String featName, boolean switchedOn) {
        final Button button = newButton();
        final String finalfeatName = featName.replace("OnOff_", "");
        final boolean loaded = Preferences.loadPrefBool(finalfeatName, featNum, switchedOn);
        showOnOff(button, finalfeatName, loaded);
        button.setOnClickListener(new View.OnClickListener() {
            boolean isOn = loaded;

            public void onClick(View v) {
                isOn = !isOn;
                Preferences.changeFeatureBool(finalfeatName, featNum, isOn);
                showOnOff(button, finalfeatName, isOn);
            }
        });
        linLayout.addView(button);
    }

    private void showOnOff(Button button, String featName, boolean isOn) {
        button.setText(Html.fromHtml(featName + (isOn ? ": ON" : ": OFF")));
        button.setBackground(buttonBackground(isOn ? BtnON : BtnOFF));
    }

    //It opens a dialog instead of using the Spinner view, whose list doesn't show over some games and on some devices
    private void Spinner(LinearLayout linLayout, final int featNum, final String featName, final String list) {
        final String[] items = list.split(",");
        int loaded = Preferences.loadPrefInt(featName, featNum);
        if (loaded < 0 || loaded >= items.length) loaded = 0;
        if (featNum == THEME) setTheme(loaded);

        final Button button = newButton();
        showValue(button, featName, items[loaded] + " ▾");
        final int finalLoaded = loaded;
        button.setOnClickListener(new View.OnClickListener() {
            int selected = finalLoaded;

            @Override
            public void onClick(View v) {
                AlertDialog dialog = DialogHelper.builder(getContext)
                        .setTitle(Html.fromHtml(featName))
                        .setSingleChoiceItems(items, selected, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int position) {
                                selected = position;
                                Preferences.changeFeatureInt(items[position], featNum, position);
                                showValue(button, featName, items[position] + " ▾");
                                if (featNum == THEME) setTheme(position);
                                dialog.dismiss();
                            }
                        }).create();
                DialogHelper.show(getContext, dialog);
            }
        });
        linLayout.addView(button);
    }

    //Used by both InputValue (int) and InputLValue (long)
    private void InputNum(LinearLayout linLayout, final int featNum, final String featName, final long maxValue, final boolean isLong) {
        final Button button = newButton();
        long loaded = isLong ? Preferences.loadPrefLong(featName, featNum) : Preferences.loadPrefInt(featName, featNum);
        showValue(button, featName, String.valueOf(loaded));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final EditText editText = new EditText(getContext);
                if (maxValue != 0) editText.setHint(Lang.t("Max value: ") + maxValue);
                editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
                editText.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
                editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(isLong ? 20 : 11)});

                showInput(Lang.t("Input number"), editText, new Runnable() {
                    @Override
                    public void run() {
                        String input = editText.getText().toString();
                        long num;
                        try {
                            num = input.isEmpty() ? 0 : Long.parseLong(input);
                        } catch (NumberFormatException ex) {
                            //Either too big or something like "1-2"
                            if (!input.matches("-?[0-9]+")) {
                                toast(Lang.t("Invalid number"));
                                return;
                            }
                            num = input.startsWith("-") ? Long.MIN_VALUE : Long.MAX_VALUE;
                        }
                        if (!isLong) num = Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, num));
                        if (maxValue != 0) num = Math.min(num, maxValue);

                        showValue(button, featName, String.valueOf(num));
                        if (isLong) Preferences.changeFeatureLong(featName, featNum, num);
                        else Preferences.changeFeatureInt(featName, featNum, (int) num);
                    }
                });
            }
        });
        linLayout.addView(button);
    }

    private void InputText(LinearLayout linLayout, final int featNum, final String featName) {
        final Button button = newButton();
        final String loaded = Preferences.loadPrefString(featName, featNum);
        showValue(button, featName, loaded);
        button.setOnClickListener(new View.OnClickListener() {
            String current = loaded;

            @Override
            public void onClick(View view) {
                final EditText editText = new EditText(getContext);
                editText.setSingleLine(true);
                editText.setText(current);
                editText.setSelection(editText.length());

                showInput(Lang.t("Input text"), editText, new Runnable() {
                    @Override
                    public void run() {
                        current = editText.getText().toString();
                        showValue(button, featName, current);
                        Preferences.changeFeatureString(featName, featNum, current);
                    }
                });
            }
        });
        linLayout.addView(button);
    }

    private void showInput(String title, EditText editText, final Runnable onConfirm) {
        editText.setTextColor(TEXT_COLOR_2);
        editText.setHintTextColor(Color.GRAY);
        FrameLayout frame = new FrameLayout(getContext);
        frame.setPadding(dp(20), dp(8), dp(20), 0);
        frame.addView(editText);

        AlertDialog dialog = DialogHelper.builder(getContext)
                .setTitle(title)
                .setView(frame)
                .setNegativeButton(Lang.t("Cancel"), null)
                .setPositiveButton(Lang.t("OK"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int whichButton) {
                        onConfirm.run();
                    }
                }).create();
        editText.requestFocus();
        if (dialog.getWindow() != null) //Open the keyboard with the dialog, and close it as well
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        DialogHelper.show(getContext, dialog);
    }

    private void CheckBox(LinearLayout linLayout, final int featNum, final String featName, boolean switchedOn) {
        final CheckBox checkBox = new CheckBox(getContext);
        checkBox.setText(featName);
        checkBox.setTextColor(TEXT_COLOR_2);
        addThemed(new Runnable() {
            @Override
            public void run() {
                checkBox.setButtonTintList(ColorStateList.valueOf(ACCENT_COLOR));
            }
        });
        checkBox.setChecked(Preferences.loadPrefBool(featName, featNum, switchedOn));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Preferences.changeFeatureBool(featName, featNum, isChecked);
            }
        });
        linLayout.addView(checkBox);
    }

    private void RadioButton(LinearLayout linLayout, final int featNum, final String featName, final String list) {
        //Credit: LoraZalora
        final String[] items = list.split(",");

        final TextView textView = new TextView(getContext);
        textView.setTextColor(TEXT_COLOR_2);

        final RadioGroup radioGroup = new RadioGroup(getContext);
        radioGroup.setPadding(dp(8), dp(5), dp(8), dp(5));
        radioGroup.setOrientation(LinearLayout.VERTICAL);
        radioGroup.addView(textView);

        for (final String radioName : items) {
            final RadioButton Radioo = new RadioButton(getContext);
            Radioo.setText(radioName);
            Radioo.setTextColor(Color.LTGRAY);
            addThemed(new Runnable() {
                @Override
                public void run() {
                    Radioo.setButtonTintList(ColorStateList.valueOf(ACCENT_COLOR));
                }
            });
            Radioo.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showValue(textView, featName, radioName);
                    Preferences.changeFeatureInt(featName, featNum, radioGroup.indexOfChild(Radioo));
                }
            });
            radioGroup.addView(Radioo);
        }

        //The first index is 1, because 0 is the text. 0 means nothing was selected yet
        int index = Preferences.loadPrefInt(featName, featNum);
        if (index > 0 && index <= items.length) {
            showValue(textView, featName, items[index - 1]);
            ((RadioButton) radioGroup.getChildAt(index)).setChecked(true);
        } else {
            showValue(textView, featName, "");
        }
        linLayout.addView(radioGroup);
    }

    private void Collapse(LinearLayout linLayout, final String text, final boolean expanded) {
        LinearLayout.LayoutParams layoutParamsLL = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParamsLL.setMargins(0, dp(3), 0, 0);

        LinearLayout collapse = new LinearLayout(getContext);
        collapse.setLayoutParams(layoutParamsLL);
        collapse.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout collapseSub = new LinearLayout(getContext);
        collapseSub.setPadding(0, dp(3), 0, dp(3));
        collapseSub.setOrientation(LinearLayout.VERTICAL);
        collapseSub.setBackgroundColor(CollapseSubColor);
        mCollapse = collapseSub;

        final TextView textView = new TextView(getContext);
        textView.setBackgroundColor(CollapseColor);
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(0, dp(9), 0, dp(9));
        showCollapse(textView, collapseSub, text, expanded);
        textView.setOnClickListener(new View.OnClickListener() {
            boolean isExpanded = expanded;

            @Override
            public void onClick(View v) {
                isExpanded = !isExpanded;
                showCollapse(textView, collapseSub, text, isExpanded);
            }
        });
        collapse.addView(textView);
        collapse.addView(collapseSub);
        linLayout.addView(collapse);
    }

    private void showCollapse(TextView title, View content, String text, boolean expanded) {
        String arrow = expanded ? "△" : "▽";
        title.setText(arrow + " " + text + " " + arrow);
        content.setVisibility(expanded ? View.VISIBLE : View.GONE);
    }

    private void Category(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setBackgroundColor(CategoryBG);
        textView.setText(Html.fromHtml(text.replace("\n", "<br/>")));
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(dp(4), dp(4), dp(4), dp(4));
        linLayout.addView(textView);
    }

    private void TextView(LinearLayout linLayout, String text) {
        TextView textView = new TextView(getContext);
        textView.setText(Html.fromHtml(text));
        textView.setTextColor(TEXT_COLOR_2);
        textView.setPadding(dp(8), dp(4), dp(8), dp(4));
        linLayout.addView(textView);
    }

    private void WebTextView(LinearLayout linLayout, String text) {
        WebView wView = new WebView(getContext);
        wView.loadData(text, "text/html", "utf-8");
        wView.setBackgroundColor(Color.TRANSPARENT);
        wView.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        linLayout.addView(wView);
    }

    //********** Appearance **********//
    private void addThemed(Runnable painter) {
        themed.add(painter);
        painter.run();
    }

    private void setTheme(int index) {
        if (index < 0 || index >= THEMES.length || ACCENT_COLOR == THEMES[index]) return;
        ACCENT_COLOR = THEMES[index];
        for (Runnable painter : themed) painter.run();
    }

    private Button newButton() {
        Button button = new Button(getContext);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams.setMargins(dp(6), dp(3), dp(6), dp(3));
        button.setLayoutParams(layoutParams);
        button.setMinHeight(dp(40));
        button.setMinimumHeight(dp(40));
        button.setStateListAnimator(null); //No shadow
        button.setTextColor(TEXT_COLOR_2);
        button.setAllCaps(false); //Disable caps to support html
        button.setBackground(buttonBackground(BTN_COLOR));
        return button;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private RippleDrawable buttonBackground(int color) {
        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#40FFFFFF")), rounded(color, BTN_CORNER), null);
    }

    //Shows "name: value" with the value in the accent color. The name supports HTML, the value doesn't
    private void showValue(final TextView textView, final String name, String value) {
        boolean isNew = textView.getTag() == null;
        textView.setTag(value);
        Runnable painter = new Runnable() {
            @Override
            public void run() {
                String color = String.format("#%06X", ACCENT_COLOR & 0xFFFFFF);
                textView.setText(Html.fromHtml(name + ": <font color='" + color + "'>"
                        + TextUtils.htmlEncode(String.valueOf(textView.getTag())) + "</font>"));
            }
        };
        if (isNew) addThemed(painter);
        else painter.run();
    }

    private void toast(String text) {
        Toast.makeText(getContext, text, Toast.LENGTH_LONG).show();
    }

    private boolean isViewCollapsed() {
        return mCollapsed.getVisibility() == View.VISIBLE;
    }

    private int dp(int i) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, (float) i, getContext.getResources().getDisplayMetrics());
    }

    public void setVisibility(int view) {
        if (rootFrame.getVisibility() != view) rootFrame.setVisibility(view);
    }

    public void onDestroy() {
        if (destroyed) return;
        destroyed = true;
        handler.removeCallbacksAndMessages(null);
        if (mWindowManager != null) mWindowManager.removeView(rootFrame);
    }
}
