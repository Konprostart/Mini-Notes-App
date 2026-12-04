package com.konprostart.mininotes;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public final class MainActivity extends Activity {

    private NoteStore store;
    private NotesAdapter adapter;
    private ListView listView;
    private View emptyState;
    private TextView countLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = new NoteStore(this);
        adapter = new NotesAdapter(this, new NotesAdapter.OnDeleteClickListener() {
            @Override
            public void onDelete(Note note) {
                deleteNote(note);
            }
        });

        listView = findViewById(R.id.noteList);
        emptyState = findViewById(R.id.emptyState);
        countLabel = findViewById(R.id.countLabel);

        listView.setAdapter(adapter);

        View.OnClickListener addListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddSheet();
            }
        };

        ImageButton addButton = findViewById(R.id.addButton);
        addButton.setOnClickListener(addListener);
        findViewById(R.id.emptyAddButton).setOnClickListener(addListener);

        render(store.loadAll());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-read so the list is correct if the data ever changes elsewhere.
        render(store.loadAll());
    }

    private void render(List<Note> notes) {
        adapter.submit(notes);
        boolean empty = notes.isEmpty();
        listView.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        countLabel.setText(countText(notes.size()));
    }

    private String countText(int count) {
        if (count == 0) {
            return getString(R.string.note_count_empty);
        }
        if (count == 1) {
            return getString(R.string.note_count_one, count);
        }
        return getString(R.string.note_count_many, count);
    }

    private void showAddSheet() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_note);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setDimAmount(0.6f);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }

        final EditText titleInput = dialog.findViewById(R.id.titleInput);
        final EditText bodyInput = dialog.findViewById(R.id.bodyInput);
        Button saveButton = dialog.findViewById(R.id.saveButton);
        Button cancelButton = dialog.findViewById(R.id.cancelButton);

        titleInput.requestFocus();
        showKeyboard(titleInput);

        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = titleInput.getText().toString().trim();
                String body = bodyInput.getText().toString().trim();
                if (title.isEmpty() && body.isEmpty()) {
                    Toast.makeText(MainActivity.this, R.string.empty_note_error, Toast.LENGTH_SHORT).show();
                    return;
                }
                render(store.add(title, body));
                hideKeyboard(titleInput);
                dialog.dismiss();
            }
        });

        cancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideKeyboard(titleInput);
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void deleteNote(Note note) {
        render(store.remove(note.getId()));
        Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
    }

    private void showKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}
