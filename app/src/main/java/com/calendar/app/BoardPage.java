package com.calendar.app;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

class BoardPage extends Page implements BoardView.Listener {

    private BoardView board;
    private TextView nameText;
    private LinearLayout tools;
    private JSONObject current;

    BoardPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(10), Ui.dp(6), Ui.dp(8), Ui.dp(6));

        LinearLayout nameBtn = new LinearLayout(a);
        nameBtn.setGravity(Gravity.CENTER_VERTICAL);
        nameBtn.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(2), Ui.dp(6));
        nameBtn.setBackground(Ui.press(0, 8));
        nameText = Ui.text(a, "", 20, Theme.text, true);
        nameText.setMaxLines(1);
        nameBtn.addView(nameText);
        nameBtn.addView(Ui.icon(a, R.drawable.ic_drop, Theme.sub), new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
        nameBtn.setOnClickListener(v -> menu());
        top.addView(nameBtn, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView fit = Ui.iconButton(a, R.drawable.ic_center, Theme.text);
        fit.setOnClickListener(v -> {
            board.fit();
            save();
        });
        top.addView(fit);
        ImageView add = Ui.iconButton(a, R.drawable.ic_add, Theme.text);
        add.setOnClickListener(v -> addCenter());
        top.addView(add);
        col.addView(top);
        col.addView(Ui.divider(a));

        FrameLayout holder = new FrameLayout(a);
        board = new BoardView(a);
        board.accent = Theme.accent;
        board.listener = this;
        holder.addView(board, new FrameLayout.LayoutParams(-1, -1));

        tools = new LinearLayout(a);
        tools.setPadding(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
        tools.setBackground(Ui.round(0xFFFFFFFF, 14));
        tools.setElevation(Ui.dp(6));
        tools.setVisibility(View.GONE);
        tools.addView(tool(R.drawable.ic_edit, "Edit", v -> {
            if (board.selected != null) edit(board.selected);
        }));
        tools.addView(tool(R.drawable.ic_add, "Branch", v -> addLinked()));
        tools.addView(tool(R.drawable.ic_palette, "Color", v -> pickColor()));
        tools.addView(tool(R.drawable.ic_unlink, "Unlink", v -> {
            if (board.selected == null) return;
            if (board.linkCount(board.selected) == 0) {
                Toast.makeText(a, "Drag the dot on the right edge to another box to connect", Toast.LENGTH_SHORT).show();
                return;
            }
            board.unlinkAll(board.selected);
            save();
        }));
        tools.addView(tool(R.drawable.ic_delete, "Delete", v -> {
            if (board.selected == null) return;
            board.removeBox(board.selected);
            save();
        }));
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        tl.bottomMargin = Ui.dp(16);
        holder.addView(tools, tl);

        col.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1));

        load(Boards.current());
        return col;
    }

    private View tool(int icon, String label, View.OnClickListener click) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x1F000000), null, Ui.round(0xFFFFFFFF, 10)));
        t.addView(Ui.icon(a, icon, 0xFF3C4043), new LinearLayout.LayoutParams(Ui.dp(22), Ui.dp(22)));
        TextView l = Ui.text(a, label, 11, 0xFF3C4043, true);
        l.setPadding(0, Ui.dp(2), 0, 0);
        t.addView(l);
        t.setOnClickListener(click);
        return t;
    }

    private void load(JSONObject b) {
        current = b;
        nameText.setText(b.optString("name", "Board"));
        board.load(b);
    }

    private void save() {
        if (current == null || board == null) return;
        try {
            board.save(current);
            Boards.put(current);
        } catch (Exception ignored) {
        }
    }

    @Override
    void leave() {
        save();
    }

    @Override
    public void selected(BoardView.Box b) {
        tools.setVisibility(b == null ? View.GONE : View.VISIBLE);
    }

    @Override
    public void changed() {
        save();
    }

    @Override
    public void edit(BoardView.Box b) {
        EditText e = new EditText(a);
        e.setText(b.text);
        e.setSelection(e.getText().length());
        e.setHint("What's the idea?");
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.sub);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setMinLines(2);
        e.setMaxLines(8);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        wrap.addView(e);
        AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(b.text.isEmpty() ? "New idea" : "Edit idea")
                .setView(wrap)
                .setPositiveButton("Done", (d, w) -> {
                    board.setText(b, e.getText().toString().trim());
                    save();
                })
                .setNegativeButton("Cancel", null)
                .create();
        if (dlg.getWindow() != null) dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dlg.show();
        e.requestFocus();
    }

    @Override
    public void create(float x, float y) {
        BoardView.Box nb = board.addBox(x - 90, y - 22, "", 1);
        board.select(nb);
        save();
        edit(nb);
    }

    private void addCenter() {
        float x = board.worldX(board.getWidth() / 2f);
        float y = board.worldY(board.getHeight() / 2f);
        int tries = 0;
        while (board.hit(board.sx(x), board.sy(y)) != null && tries < 20) {
            x += 24;
            y += 24;
            tries++;
        }
        create(x, y);
    }

    private void addLinked() {
        BoardView.Box s = board.selected;
        if (s == null) return;
        float y = s.y;
        float x = s.x + 240;
        int tries = 0;
        while (board.hit(board.sx(x + 10), board.sy(y + 10)) != null && tries < 20) {
            y += 80;
            tries++;
        }
        BoardView.Box nb = board.addBox(x, y, "", s.color);
        board.toggleLink(s.id, nb.id);
        board.select(nb);
        save();
        edit(nb);
    }

    private void pickColor() {
        BoardView.Box b = board.selected;
        if (b == null) return;
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER);
        row.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(8));
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Box color").setView(row).create();
        for (int i = 0; i < BoardView.colors.length; i++) {
            View c = new View(a);
            c.setBackground(Ui.oval(BoardView.colors[i], i == b.color ? Theme.accent : 0xFFBDBDBD));
            int idx = i;
            c.setOnClickListener(v -> {
                board.setColor(b, idx);
                save();
                dlg.dismiss();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(34), Ui.dp(34));
            lp.leftMargin = Ui.dp(5);
            lp.rightMargin = Ui.dp(5);
            row.addView(c, lp);
        }
        dlg.show();
    }

    private void menu() {
        save();
        List<JSONObject> all = Boards.all();
        String[] items = new String[all.size() + 3];
        int cur = current == null ? -1 : current.optInt("id");
        for (int i = 0; i < all.size(); i++) {
            String n = all.get(i).optString("name", "Board");
            items[i] = all.get(i).optInt("id") == cur ? n + "  ✓" : n;
        }
        items[all.size()] = "New board";
        items[all.size() + 1] = "Rename this board";
        items[all.size() + 2] = "Delete this board";
        new AlertDialog.Builder(a)
                .setTitle("Boards")
                .setItems(items, (d, which) -> {
                    if (which < all.size()) {
                        JSONObject b = all.get(which);
                        Boards.setCurrent(b.optInt("id"));
                        load(b);
                    } else if (which == all.size()) {
                        askName("New board", "", name -> load(Boards.create(name)));
                    } else if (which == all.size() + 1) {
                        askName("Rename board", current.optString("name"), name -> {
                            try {
                                current.put("name", name);
                            } catch (Exception ignored) {
                            }
                            nameText.setText(name);
                            save();
                        });
                    } else {
                        new AlertDialog.Builder(a)
                                .setTitle("Delete \"" + current.optString("name") + "\"?")
                                .setMessage("All the ideas on this board will be gone.")
                                .setPositiveButton("Delete", (dd, w) -> {
                                    Boards.remove(current.optInt("id"));
                                    current = null;
                                    load(Boards.current());
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                    }
                })
                .show();
    }

    interface Named {
        void got(String name);
    }

    private void askName(String title, String start, Named done) {
        EditText e = new EditText(a);
        e.setText(start);
        e.setSelection(start.length());
        e.setSingleLine(true);
        e.setHint("Board name");
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.sub);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        wrap.addView(e);
        AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("OK", (d, w) -> {
                    String n = e.getText().toString().trim();
                    done.got(n.isEmpty() ? "Untitled" : n);
                })
                .setNegativeButton("Cancel", null)
                .create();
        if (dlg.getWindow() != null) dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dlg.show();
        e.requestFocus();
    }
}
