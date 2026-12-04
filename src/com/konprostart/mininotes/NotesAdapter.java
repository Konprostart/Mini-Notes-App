package com.konprostart.mininotes;

import android.content.Context;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Simple ListView adapter: one note per card row. */
public final class NotesAdapter extends BaseAdapter {

    public interface OnDeleteClickListener {
        void onDelete(Note note);
    }

    private final Context context;
    private final OnDeleteClickListener deleteListener;
    private final List<Note> notes = new ArrayList<>();

    public NotesAdapter(Context context, OnDeleteClickListener deleteListener) {
        this.context = context;
        this.deleteListener = deleteListener;
    }

    public void submit(List<Note> newNotes) {
        notes.clear();
        if (newNotes != null) {
            notes.addAll(newNotes);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return notes.size();
    }

    @Override
    public Note getItem(int position) {
        return notes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return notes.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_note, parent, false);
        }
        final Note note = getItem(position);

        TextView title = view.findViewById(R.id.noteTitle);
        TextView body = view.findViewById(R.id.noteBody);
        TextView time = view.findViewById(R.id.noteTime);
        ImageButton delete = view.findViewById(R.id.deleteButton);

        title.setText(note.hasTitle() ? note.getTitle() : context.getString(R.string.untitled));

        if (note.hasBody()) {
            body.setVisibility(View.VISIBLE);
            body.setText(note.getBody());
        } else {
            body.setVisibility(View.GONE);
        }

        time.setText(formatTime(note.getCreatedAt()));

        delete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteListener.onDelete(note);
            }
        });

        return view;
    }

    private CharSequence formatTime(long createdAt) {
        long now = System.currentTimeMillis();
        long diff = Math.max(0L, now - createdAt);
        long minutes = diff / 60000L;
        if (minutes < 1) {
            return context.getString(R.string.just_now);
        }
        if (minutes < 60) {
            return context.getString(R.string.minutes_ago, (int) minutes);
        }
        long hours = minutes / 60L;
        if (hours < 24) {
            return context.getString(R.string.hours_ago, (int) hours);
        }
        long days = hours / 24L;
        if (days < 7) {
            return context.getString(R.string.days_ago, (int) days);
        }
        return DateUtils.formatDateTime(context, createdAt,
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH);
    }
}
