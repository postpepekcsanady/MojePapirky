package cz.postpepek.mojepapirky;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SCREEN_BOARD = 0;
    private static final int SCREEN_EDITOR = 1;
    private static final int SCREEN_SETTINGS = 2;

    private static final String FILTER_ALL = "Vše";
    private static final String[] LABELS = {
            Note.LABEL_NONE,
            Note.LABEL_IMPORTANT,
            Note.LABEL_MEETING,
            Note.LABEL_TASK,
            Note.LABEL_CLIP,
            Note.LABEL_IDEA
    };
    private static final int[] NOTE_COLORS = {
            0xFFFFE88A,
            0xFFFFC6D9,
            0xFFCDEBFF,
            0xFFD5F5D5,
            0xFFFFD3A6,
            0xFFE1D3FF,
            0xFFFFFFFF
    };
    private static final String[] COLOR_NAMES = {
            "Žlutá", "Růžová", "Modrá", "Zelená", "Oranžová", "Fialová", "Bílá"
    };
    private static final String[] SIZE_NAMES = {
            "Malý", "Střední", "Velký", "Celý řádek"
    };
    private static final String[] ALIGN_NAMES = {
            "Vlevo", "Střed", "Vpravo"
    };

    private final List<Note> notes = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("d. M. yyyy HH:mm", Locale.getDefault());
    private NoteStore store;
    private int currentScreen = SCREEN_BOARD;
    private String activeFilter = FILTER_ALL;
    private EditText searchInput;
    private GridLayout notesGrid;

    private Note editingNote;
    private boolean editingExisting;
    private EditText editorTitle;
    private EditText editorBody;
    private TextView editorFontValue;
    private LinearLayout editorLabelRow;
    private LinearLayout editorColorRow;
    private LinearLayout editorSizeRow;
    private LinearLayout editorAlignRow;
    private CheckBox editorPinned;
    private CheckBox editorBold;

    private int settingsColor;
    private int settingsFontSize;
    private int settingsCardSize;
    private int settingsAlignment;
    private boolean settingsBold;
    private TextView settingsFontValue;
    private LinearLayout settingsColorRow;
    private LinearLayout settingsSizeRow;
    private LinearLayout settingsAlignRow;
    private CheckBox settingsBoldCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new NoteStore(this);
        notes.addAll(store.loadNotes());
        showBoard();
    }

    @Override
    protected void onPause() {
        if (currentScreen == SCREEN_EDITOR) {
            persistEditor(false);
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (currentScreen == SCREEN_EDITOR) {
            saveEditorAndShowBoard();
        } else if (currentScreen == SCREEN_SETTINGS) {
            showBoard();
        } else {
            super.onBackPressed();
        }
    }

    private void showBoard() {
        currentScreen = SCREEN_BOARD;
        editingNote = null;
        editingExisting = false;

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.rgb(245, 247, 251));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(14), dp(12), dp(10));
        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Moje papírky");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(Color.rgb(30, 41, 59));
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button settingsButton = secondaryButton("Nastavení");
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showSettings();
            }
        });
        header.addView(settingsButton, wrapWrap());
        root.addView(header, matchWrap());

        searchInput = new EditText(this);
        searchInput.setHint("Hledat v poznámkách");
        searchInput.setSingleLine(true);
        searchInput.setTextSize(16);
        searchInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        searchInput.setBackground(rounded(Color.WHITE, dp(10), Color.rgb(203, 213, 225), 1));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { renderBoardNotes(); }
            @Override public void afterTextChanged(Editable editable) { }
        });
        LinearLayout.LayoutParams searchParams = matchWrap();
        searchParams.setMargins(0, dp(12), 0, dp(8));
        root.addView(searchInput, searchParams);

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterScroll.addView(filterRow, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        addFilterButton(filterRow, FILTER_ALL);
        for (String label : LABELS) {
            if (!Note.LABEL_NONE.equals(label)) {
                addFilterButton(filterRow, label);
            }
        }
        root.addView(filterScroll, matchWrap());

        ScrollView boardScroll = new ScrollView(this);
        boardScroll.setFillViewport(true);
        notesGrid = new GridLayout(this);
        notesGrid.setColumnCount(2);
        notesGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        notesGrid.setUseDefaultMargins(false);
        notesGrid.setPadding(0, dp(8), 0, dp(84));
        boardScroll.addView(notesGrid, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(boardScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1));

        Button addButton = primaryButton("+");
        addButton.setTextSize(28);
        addButton.setContentDescription("Přidat nový papírek");
        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showEditor(store.createNote(), false);
            }
        });
        FrameLayout.LayoutParams addParams = new FrameLayout.LayoutParams(dp(62), dp(62), Gravity.BOTTOM | Gravity.END);
        addParams.setMargins(0, 0, dp(18), dp(18));
        frame.addView(addButton, addParams);

        setContentView(frame);
        renderBoardNotes();
    }

    private void addFilterButton(LinearLayout row, final String filter) {
        Button button = optionButton(filter, activeFilter.equals(filter));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                activeFilter = filter;
                showBoard();
            }
        });
        LinearLayout.LayoutParams params = wrapWrap();
        params.setMargins(0, 0, dp(7), 0);
        row.addView(button, params);
    }

    private void renderBoardNotes() {
        if (notesGrid == null) {
            return;
        }
        notesGrid.removeAllViews();
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<Note> visible = new ArrayList<>();
        for (Note note : notes) {
            boolean filterMatches = FILTER_ALL.equals(activeFilter) || activeFilter.equals(note.label);
            boolean queryMatches = query.isEmpty()
                    || note.title.toLowerCase(Locale.getDefault()).contains(query)
                    || note.body.toLowerCase(Locale.getDefault()).contains(query);
            if (filterMatches && queryMatches) {
                visible.add(note);
            }
        }
        Collections.sort(visible, new Comparator<Note>() {
            @Override
            public int compare(Note first, Note second) {
                if (first.pinned != second.pinned) {
                    return first.pinned ? -1 : 1;
                }
                return Long.compare(second.updatedAt, first.updatedAt);
            }
        });

        if (visible.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(notes.isEmpty()
                    ? "Zatím tu není žádný papírek.\nKlepněte na + a vytvořte první poznámku."
                    : "Tomuto hledání nebo filtru nic neodpovídá.");
            empty.setTextSize(17);
            empty.setTextColor(Color.rgb(100, 116, 139));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(24), dp(70), dp(24), dp(70));
            GridLayout.LayoutParams emptyParams = new GridLayout.LayoutParams();
            emptyParams.width = getResources().getDisplayMetrics().widthPixels - dp(24);
            emptyParams.columnSpec = GridLayout.spec(0, 2);
            notesGrid.addView(empty, emptyParams);
            return;
        }

        for (Note note : visible) {
            addNoteCard(note);
        }
    }

    private void addNoteCard(final Note note) {
        int span = note.cardSize >= 2 ? 2 : 1;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int availableWidth = screenWidth - dp(24);
        int cardWidth = span == 2 ? availableWidth - dp(8) : availableWidth / 2 - dp(8);
        int[] heights = {dp(142), dp(194), dp(248), dp(330)};

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(13), dp(11), dp(13), dp(10));
        card.setBackground(rounded(note.color, dp(7), darken(note.color, 0.18f), 1));
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showEditor(note, true);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View view) {
                note.pinned = !note.pinned;
                note.updatedAt = System.currentTimeMillis();
                store.saveNotes(notes);
                Toast.makeText(MainActivity.this,
                        note.pinned ? "Papírek připnutý nahoru." : "Připnutí zrušené.",
                        Toast.LENGTH_SHORT).show();
                renderBoardNotes();
                return true;
            }
        });

        int textColor = readableTextColor(note.color);
        LinearLayout topLine = new LinearLayout(this);
        topLine.setOrientation(LinearLayout.HORIZONTAL);
        topLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = new TextView(this);
        label.setText(Note.LABEL_NONE.equals(note.label) ? "Poznámka" : note.label);
        label.setTextSize(12);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setTextColor(textColor);
        label.setPadding(dp(7), dp(3), dp(7), dp(3));
        label.setBackground(rounded(withAlpha(Color.WHITE, 120), dp(10), withAlpha(textColor, 70), 1));
        topLine.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        if (note.pinned) {
            TextView pin = new TextView(this);
            pin.setText("Připnuto");
            pin.setTextSize(11);
            pin.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            pin.setTextColor(textColor);
            topLine.addView(pin, wrapWrap());
        }
        card.addView(topLine, matchWrap());

        if (!note.title.trim().isEmpty()) {
            TextView noteTitle = new TextView(this);
            noteTitle.setText(note.title);
            noteTitle.setTextSize(Math.min(26, note.fontSize + 2));
            noteTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            noteTitle.setTextColor(textColor);
            noteTitle.setMaxLines(2);
            noteTitle.setGravity(textGravity(note.alignment));
            LinearLayout.LayoutParams titleParams = matchWrap();
            titleParams.setMargins(0, dp(8), 0, 0);
            card.addView(noteTitle, titleParams);
        }

        TextView body = new TextView(this);
        body.setText(note.body.trim().isEmpty() ? "Prázdný papírek" : note.body);
        body.setTextSize(note.fontSize);
        body.setTypeface(Typeface.DEFAULT, note.bold ? Typeface.BOLD : Typeface.NORMAL);
        body.setTextColor(note.body.trim().isEmpty() ? withAlpha(textColor, 130) : textColor);
        body.setGravity(textGravity(note.alignment));
        body.setMaxLines(note.cardSize == 0 ? 3 : note.cardSize == 1 ? 5 : note.cardSize == 2 ? 8 : 12);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1);
        bodyParams.setMargins(0, dp(7), 0, dp(5));
        card.addView(body, bodyParams);

        TextView date = new TextView(this);
        date.setText(dateFormat.format(new Date(note.updatedAt)));
        date.setTextSize(11);
        date.setTextColor(withAlpha(textColor, 150));
        date.setGravity(Gravity.END);
        card.addView(date, matchWrap());

        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = cardWidth;
        params.height = heights[note.cardSize];
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, span);
        params.setMargins(dp(4), dp(4), dp(4), dp(4));
        notesGrid.addView(card, params);
    }

    private void showEditor(Note note, boolean existing) {
        currentScreen = SCREEN_EDITOR;
        editingNote = note;
        editingExisting = existing;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(245, 247, 251));
        root.setPadding(dp(12), dp(12), dp(12), dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Button back = secondaryButton("Zpět");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { saveEditorAndShowBoard(); }
        });
        header.addView(back, wrapWrap());

        TextView heading = new TextView(this);
        heading.setText(existing ? "Upravit papírek" : "Nový papírek");
        heading.setTextSize(21);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(Color.rgb(30, 41, 59));
        heading.setGravity(Gravity.CENTER);
        header.addView(heading, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button save = primaryButton("Uložit");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { saveEditorAndShowBoard(); }
        });
        header.addView(save, wrapWrap());
        root.addView(header, matchWrap());

        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(0, dp(10), 0, dp(24));
        scroll.addView(form, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1));

        editorTitle = new EditText(this);
        editorTitle.setHint("Nadpis (nepovinný)");
        editorTitle.setText(note.title);
        editorTitle.setSingleLine(true);
        editorTitle.setTextSize(19);
        editorTitle.setPadding(dp(13), dp(10), dp(13), dp(10));
        editorTitle.setBackground(rounded(Color.WHITE, dp(9), Color.rgb(203, 213, 225), 1));
        form.addView(editorTitle, matchWrap());

        editorBody = new EditText(this);
        editorBody.setHint("Napište poznámku...");
        editorBody.setText(note.body);
        editorBody.setMinLines(9);
        editorBody.setGravity(Gravity.TOP | Gravity.START);
        editorBody.setPadding(dp(15), dp(14), dp(15), dp(14));
        LinearLayout.LayoutParams bodyParams = matchWrap();
        bodyParams.setMargins(0, dp(10), 0, dp(4));
        form.addView(editorBody, bodyParams);

        editorPinned = new CheckBox(this);
        editorPinned.setText("Připnout papírek nahoru");
        editorPinned.setTextSize(16);
        editorPinned.setChecked(note.pinned);
        form.addView(editorPinned, matchWrap());

        addSectionTitle(form, "Značka papírku");
        editorLabelRow = horizontalOptions(form);
        rebuildEditorLabels();

        addSectionTitle(form, "Barva papírku");
        editorColorRow = horizontalOptions(form);
        rebuildEditorColors();

        addSectionTitle(form, "Velikost písma");
        LinearLayout fontRow = new LinearLayout(this);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        fontRow.setGravity(Gravity.CENTER_VERTICAL);
        Button fontMinus = compactButton("−", "Zmenšit písmo");
        fontMinus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                editingNote.fontSize = Math.max(12, editingNote.fontSize - 2);
                refreshEditorPreview();
            }
        });
        fontRow.addView(fontMinus, compactParams());
        editorFontValue = valueText();
        fontRow.addView(editorFontValue, new LinearLayout.LayoutParams(0, dp(40), 1));
        Button fontPlus = compactButton("+", "Zvětšit písmo");
        fontPlus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                editingNote.fontSize = Math.min(36, editingNote.fontSize + 2);
                refreshEditorPreview();
            }
        });
        fontRow.addView(fontPlus, compactParams());
        form.addView(fontRow, matchWrap());

        editorBold = new CheckBox(this);
        editorBold.setText("Tučné písmo");
        editorBold.setTextSize(16);
        editorBold.setChecked(note.bold);
        editorBold.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                editingNote.bold = editorBold.isChecked();
                refreshEditorPreview();
            }
        });
        form.addView(editorBold, matchWrap());

        addSectionTitle(form, "Zarovnání textu");
        editorAlignRow = horizontalOptions(form);
        rebuildEditorAlignments();

        addSectionTitle(form, "Velikost papírku na nástěnce");
        editorSizeRow = horizontalOptions(form);
        rebuildEditorSizes();

        if (existing) {
            Button delete = dangerButton("Smazat papírek");
            delete.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { confirmDeleteNote(); }
            });
            LinearLayout.LayoutParams deleteParams = matchWrap();
            deleteParams.setMargins(0, dp(24), 0, 0);
            form.addView(delete, deleteParams);
        }

        setContentView(root);
        refreshEditorPreview();
    }

    private void rebuildEditorLabels() {
        editorLabelRow.removeAllViews();
        for (final String label : LABELS) {
            Button button = optionButton(label, label.equals(editingNote.label));
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    editingNote.label = label;
                    rebuildEditorLabels();
                }
            });
            addOptionView(editorLabelRow, button);
        }
    }

    private void rebuildEditorColors() {
        editorColorRow.removeAllViews();
        for (int i = 0; i < NOTE_COLORS.length; i++) {
            final int color = NOTE_COLORS[i];
            Button button = colorButton(COLOR_NAMES[i], color, color == editingNote.color);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    editingNote.color = color;
                    rebuildEditorColors();
                    refreshEditorPreview();
                }
            });
            addOptionView(editorColorRow, button);
        }
    }

    private void rebuildEditorSizes() {
        editorSizeRow.removeAllViews();
        for (int i = 0; i < SIZE_NAMES.length; i++) {
            final int size = i;
            Button button = optionButton(SIZE_NAMES[i], size == editingNote.cardSize);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    editingNote.cardSize = size;
                    rebuildEditorSizes();
                }
            });
            addOptionView(editorSizeRow, button);
        }
    }

    private void rebuildEditorAlignments() {
        editorAlignRow.removeAllViews();
        for (int i = 0; i < ALIGN_NAMES.length; i++) {
            final int alignment = i;
            Button button = optionButton(ALIGN_NAMES[i], alignment == editingNote.alignment);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    editingNote.alignment = alignment;
                    rebuildEditorAlignments();
                    refreshEditorPreview();
                }
            });
            addOptionView(editorAlignRow, button);
        }
    }

    private void refreshEditorPreview() {
        if (editorBody == null || editingNote == null) {
            return;
        }
        int textColor = readableTextColor(editingNote.color);
        editorBody.setBackground(rounded(editingNote.color, dp(8), darken(editingNote.color, 0.18f), 1));
        editorBody.setTextColor(textColor);
        editorBody.setHintTextColor(withAlpha(textColor, 130));
        editorBody.setTextSize(editingNote.fontSize);
        editorBody.setTypeface(Typeface.DEFAULT, editingNote.bold ? Typeface.BOLD : Typeface.NORMAL);
        editorBody.setGravity(Gravity.TOP | textGravity(editingNote.alignment));
        if (editorFontValue != null) {
            editorFontValue.setText(editingNote.fontSize + " pt");
        }
    }

    private void saveEditorAndShowBoard() {
        persistEditor(true);
        showBoard();
    }

    private void persistEditor(boolean showMessageForBlank) {
        if (editingNote == null || editorTitle == null || editorBody == null) {
            return;
        }
        String title = editorTitle.getText().toString().trim();
        String body = editorBody.getText().toString().trim();
        if (title.isEmpty() && body.isEmpty() && !editingExisting) {
            if (showMessageForBlank) {
                Toast.makeText(this, "Prázdný papírek nebyl uložený.", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        editingNote.title = title;
        editingNote.body = body;
        editingNote.pinned = editorPinned.isChecked();
        editingNote.bold = editorBold.isChecked();
        editingNote.updatedAt = System.currentTimeMillis();
        if (!editingExisting) {
            notes.add(editingNote);
            editingExisting = true;
        }
        store.saveNotes(notes);
    }

    private void confirmDeleteNote() {
        new AlertDialog.Builder(this)
                .setTitle("Smazat papírek?")
                .setMessage("Tuto poznámku už nepůjde obnovit.")
                .setNegativeButton("Zrušit", null)
                .setPositiveButton("Smazat", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        notes.remove(editingNote);
                        store.saveNotes(notes);
                        showBoard();
                    }
                })
                .show();
    }

    private void showSettings() {
        currentScreen = SCREEN_SETTINGS;
        settingsColor = store.getDefaultColor();
        settingsFontSize = store.getDefaultFontSize();
        settingsCardSize = store.getDefaultCardSize();
        settingsAlignment = store.getDefaultAlignment();
        settingsBold = store.getDefaultBold();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(245, 247, 251));
        root.setPadding(dp(14), dp(14), dp(14), dp(12));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = secondaryButton("Zpět");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { showBoard(); }
        });
        header.addView(back, wrapWrap());
        TextView title = new TextView(this);
        title.setText("Nastavení nových papírků");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(Color.rgb(30, 41, 59));
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(header, matchWrap());

        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(0, dp(12), 0, dp(24));
        scroll.addView(form, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1));

        TextView info = new TextView(this);
        info.setText("Tyto volby se použijí u každého nového papírku. Starší poznámky se nezmění.");
        info.setTextSize(15);
        info.setTextColor(Color.rgb(71, 85, 105));
        form.addView(info, matchWrap());

        addSectionTitle(form, "Výchozí barva");
        settingsColorRow = horizontalOptions(form);
        rebuildSettingsColors();

        addSectionTitle(form, "Výchozí velikost písma");
        LinearLayout fontRow = new LinearLayout(this);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        fontRow.setGravity(Gravity.CENTER_VERTICAL);
        Button minus = compactButton("−", "Zmenšit výchozí písmo");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                settingsFontSize = Math.max(12, settingsFontSize - 2);
                refreshSettingsFont();
            }
        });
        fontRow.addView(minus, compactParams());
        settingsFontValue = valueText();
        fontRow.addView(settingsFontValue, new LinearLayout.LayoutParams(0, dp(40), 1));
        Button plus = compactButton("+", "Zvětšit výchozí písmo");
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                settingsFontSize = Math.min(36, settingsFontSize + 2);
                refreshSettingsFont();
            }
        });
        fontRow.addView(plus, compactParams());
        form.addView(fontRow, matchWrap());
        refreshSettingsFont();

        settingsBoldCheck = new CheckBox(this);
        settingsBoldCheck.setText("Výchozí tučné písmo");
        settingsBoldCheck.setTextSize(16);
        settingsBoldCheck.setChecked(settingsBold);
        settingsBoldCheck.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { settingsBold = settingsBoldCheck.isChecked(); }
        });
        form.addView(settingsBoldCheck, matchWrap());

        addSectionTitle(form, "Výchozí zarovnání");
        settingsAlignRow = horizontalOptions(form);
        rebuildSettingsAlignments();

        addSectionTitle(form, "Výchozí velikost papírku");
        settingsSizeRow = horizontalOptions(form);
        rebuildSettingsSizes();

        Button save = primaryButton("Uložit nastavení");
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                store.saveDefaults(settingsColor, settingsFontSize, settingsCardSize, settingsBold, settingsAlignment);
                Toast.makeText(MainActivity.this, "Nastavení uložené.", Toast.LENGTH_SHORT).show();
                showBoard();
            }
        });
        LinearLayout.LayoutParams saveParams = matchWrap();
        saveParams.setMargins(0, dp(24), 0, 0);
        form.addView(save, saveParams);

        setContentView(root);
    }

    private void rebuildSettingsColors() {
        settingsColorRow.removeAllViews();
        for (int i = 0; i < NOTE_COLORS.length; i++) {
            final int color = NOTE_COLORS[i];
            Button button = colorButton(COLOR_NAMES[i], color, color == settingsColor);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    settingsColor = color;
                    rebuildSettingsColors();
                }
            });
            addOptionView(settingsColorRow, button);
        }
    }

    private void rebuildSettingsSizes() {
        settingsSizeRow.removeAllViews();
        for (int i = 0; i < SIZE_NAMES.length; i++) {
            final int size = i;
            Button button = optionButton(SIZE_NAMES[i], size == settingsCardSize);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    settingsCardSize = size;
                    rebuildSettingsSizes();
                }
            });
            addOptionView(settingsSizeRow, button);
        }
    }

    private void rebuildSettingsAlignments() {
        settingsAlignRow.removeAllViews();
        for (int i = 0; i < ALIGN_NAMES.length; i++) {
            final int alignment = i;
            Button button = optionButton(ALIGN_NAMES[i], alignment == settingsAlignment);
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    settingsAlignment = alignment;
                    rebuildSettingsAlignments();
                }
            });
            addOptionView(settingsAlignRow, button);
        }
    }

    private void refreshSettingsFont() {
        if (settingsFontValue != null) {
            settingsFontValue.setText(settingsFontSize + " pt");
        }
    }

    private LinearLayout horizontalOptions(LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(row, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        parent.addView(scroll, matchWrap());
        return row;
    }

    private void addSectionTitle(LinearLayout parent, String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(Color.rgb(51, 65, 85));
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(18), 0, dp(7));
        parent.addView(title, params);
    }

    private void addOptionView(LinearLayout row, View view) {
        LinearLayout.LayoutParams params = wrapWrap();
        params.setMargins(0, 0, dp(8), 0);
        row.addView(view, params);
    }

    private Button primaryButton(String text) {
        return styledButton(text, Color.rgb(126, 92, 32), Color.WHITE, Color.rgb(126, 92, 32));
    }

    private Button secondaryButton(String text) {
        return styledButton(text, Color.WHITE, Color.rgb(71, 85, 105), Color.rgb(203, 213, 225));
    }

    private Button dangerButton(String text) {
        return styledButton(text, Color.rgb(255, 241, 242), Color.rgb(190, 24, 93), Color.rgb(253, 164, 175));
    }

    private Button optionButton(String text, boolean selected) {
        return styledButton(
                text,
                selected ? Color.rgb(126, 92, 32) : Color.WHITE,
                selected ? Color.WHITE : Color.rgb(71, 85, 105),
                selected ? Color.rgb(126, 92, 32) : Color.rgb(203, 213, 225));
    }

    private Button colorButton(String name, int color, boolean selected) {
        Button button = styledButton(name, color, readableTextColor(color), selected ? Color.rgb(30, 41, 59) : darken(color, 0.18f));
        if (selected) {
            button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return button;
    }

    private Button compactButton(String text, String description) {
        Button button = styledButton(text, Color.WHITE, Color.rgb(30, 41, 59), Color.rgb(203, 213, 225));
        button.setTextSize(20);
        button.setContentDescription(description);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private Button styledButton(String text, int background, int foreground, int border) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(text);
        button.setTextSize(14);
        button.setTextColor(foreground);
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setBackground(rounded(background, dp(9), border, 1));
        return button;
    }

    private TextView valueText() {
        TextView value = new TextView(this);
        value.setGravity(Gravity.CENTER);
        value.setTextSize(17);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setTextColor(Color.rgb(30, 41, 59));
        return value;
    }

    private GradientDrawable rounded(int color, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) {
            drawable.setStroke(dp(strokeWidth), strokeColor);
        }
        return drawable;
    }

    private int readableTextColor(int color) {
        double luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return luminance > 0.58 ? Color.rgb(45, 39, 31) : Color.WHITE;
    }

    private int darken(int color, float amount) {
        return Color.rgb(
                Math.max(0, (int) (Color.red(color) * (1f - amount))),
                Math.max(0, (int) (Color.green(color) * (1f - amount))),
                Math.max(0, (int) (Color.blue(color) * (1f - amount))));
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int textGravity(int alignment) {
        if (alignment == 1) {
            return Gravity.CENTER_HORIZONTAL;
        }
        if (alignment == 2) {
            return Gravity.END;
        }
        return Gravity.START;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams compactParams() {
        return new LinearLayout.LayoutParams(dp(42), dp(40));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}

