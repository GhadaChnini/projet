package com.example.project;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import java.util.ArrayList;

public class PlacesListAdapter extends ArrayAdapter<PlaceDetail> {

    private Context mContext;
    private int mResource;

    private static class ViewHolder {
        TextView name;
        TextView type;
        TextView fullDistance;
    }

    public PlacesListAdapter(Context context, int resource, ArrayList<PlaceDetail> objects) {
        super(context, resource, objects);
        mContext = context;
        mResource = resource;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        PlaceDetail place = getItem(position);
        ViewHolder holder;

        if (convertView == null) {
            LayoutInflater inflater = LayoutInflater.from(mContext);
            convertView = inflater.inflate(mResource, parent, false);
            holder = new ViewHolder();
            holder.name = convertView.findViewById(R.id.textView2);
            holder.type = convertView.findViewById(R.id.textView3);
            holder.fullDistance = convertView.findViewById(R.id.textView1);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        holder.name.setText(place.getName());
        holder.type.setText(place.getType());
        holder.fullDistance.setText(place.getFullDistance());

        return convertView;
    }
}
