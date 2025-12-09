package com.example.project;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.List;

public class SpeechAdapter extends RecyclerView.Adapter<SpeechAdapter.MyViewHolder> {

    private final List<Speech> list;
    private final Activity activity;
    private String sp;
    private MyViewHolder currentHolder;

    public SpeechAdapter(List<Speech> itemsList, Activity activity) {
        this.list = itemsList;
        this.activity = activity;
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {
        public TextView answer, speak;
        public LinearLayout lin1, lin2;
        public RelativeLayout cardView;
        public ProgressBar loadingView;

        public MyViewHolder(View view) {
            super(view);
            answer = view.findViewById(R.id.textspeech);
            speak = view.findViewById(R.id.textspeech2);
            lin1 = view.findViewById(R.id.lin1);
            lin2 = view.findViewById(R.id.lin2);
            cardView = view.findViewById(R.id.cardview);
            loadingView = view.findViewById(R.id.ActivityMediaPlayerLoadingView);
        }
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_speech, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        Speech item = list.get(position);

        if (item.i == 1) {
            holder.answer.setText(item.text);
            holder.lin1.setVisibility(View.VISIBLE);
            holder.lin2.setVisibility(View.GONE);
            CardView.LayoutParams params = new CardView.LayoutParams(
                    CardView.LayoutParams.WRAP_CONTENT,
                    CardView.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(10, 10, 10, 10);
            holder.cardView.setGravity(Gravity.LEFT);
            holder.cardView.setLayoutParams(params);
        } else {
            holder.lin1.setVisibility(View.GONE);
            holder.lin2.setVisibility(View.VISIBLE);
            holder.speak.setText(item.text);

            CardView.LayoutParams params = new CardView.LayoutParams(
                    CardView.LayoutParams.WRAP_CONTENT,
                    CardView.LayoutParams.WRAP_CONTENT,
                    Gravity.RIGHT
            );
            params.setMargins(10, 10, 10, 10);
            holder.cardView.setGravity(Gravity.RIGHT);
            holder.cardView.setLayoutParams(params);

            holder.speak.setOnClickListener(v -> {
                currentHolder = holder;
                sp = holder.speak.getText().toString();
                checkConnection();
            });
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    private void fetchSpeechAudio(String text, MyViewHolder holder) {
        holder.loadingView.setVisibility(View.VISIBLE); // show loader

        new Thread(() -> {
            String url = "https://translate.google.com.vn/translate_tts?ie=UTF-8&q="
                    + text + "&tl=ar&client=tw-ob";
            MediaPlayer mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);

            try {
                mediaPlayer.setDataSource(url);
                mediaPlayer.prepare();
                mediaPlayer.start();

                mediaPlayer.setOnCompletionListener(mp -> activity.runOnUiThread(() -> {
                    holder.loadingView.setVisibility(View.GONE); // hide loader
                    mp.release();
                }));
            } catch (IOException e) {
                e.printStackTrace();
                activity.runOnUiThread(() -> holder.loadingView.setVisibility(View.GONE));
            }
        }).start();
    }

    private boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo netInfo = cm.getActiveNetworkInfo();
        return netInfo != null && netInfo.isConnectedOrConnecting();
    }

    private void checkConnection() {
        if (isOnline()) {
            fetchSpeechAudio(sp, currentHolder);
        } else {
            Toast.makeText(activity, activity.getString(R.string.messagenet), Toast.LENGTH_SHORT).show();
        }
    }
}
