package az.miyav.android.ui;

import android.widget.ArrayAdapter;
import android.widget.Filter;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Binds an exposed dropdown to a list of values and remembers the selection. */
final class Choice<T> {
    private final MaterialAutoCompleteTextView view;
    private final Function<T, String> label;
    private final List<T> values = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private T selected;
    private Runnable onChange;

    Choice(MaterialAutoCompleteTextView view, List<T> values, Function<T, String> label, T initial) {
        this.view = view;
        this.label = label;
        view.setOnItemClickListener((parent, item, position, id) -> {
            selected = this.values.get(position);
            if (onChange != null) {
                onChange.run();
            }
        });
        replace(values, initial);
    }

    /** Swaps the options, for example the districts after another city was picked. */
    void replace(List<T> next, T initial) {
        values.clear();
        values.addAll(next);
        labels.clear();
        for (T value : values) {
            labels.add(label.apply(value));
        }
        // Default autocomplete hides other cities once one label is showing.
        view.setAdapter(new ArrayAdapter<>(view.getContext(), android.R.layout.simple_list_item_1, labels) {
            @Override
            public Filter getFilter() {
                return new Filter() {
                    @Override
                    protected FilterResults performFiltering(CharSequence constraint) {
                        FilterResults results = new FilterResults();
                        results.values = labels;
                        results.count = labels.size();
                        return results;
                    }

                    @Override
                    protected void publishResults(CharSequence constraint, FilterResults results) {
                        notifyDataSetChanged();
                    }
                };
            }
        });
        select(initial);
    }

    void select(T value) {
        selected = value;
        int index = values.indexOf(value);
        view.setText(index >= 0 ? labels.get(index) : "", false);
    }

    T value() {
        return selected;
    }

    void onChange(Runnable onChange) {
        this.onChange = onChange;
    }
}
