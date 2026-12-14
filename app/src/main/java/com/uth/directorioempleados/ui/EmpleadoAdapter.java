package com.uth.directorioempleados.ui;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.directorioempleados.data.Empleado;
import com.uth.directorioempleados.databinding.ItemEmpleadoBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adaptador de la lista de empleados. */
public class EmpleadoAdapter extends RecyclerView.Adapter<EmpleadoAdapter.EmpleadoViewHolder> {

    public interface OnEmpleadoListener {
        void onEditar(Empleado empleado);

        void onEliminar(Empleado empleado);
    }

    private final List<Empleado> empleados = new ArrayList<>();
    private final OnEmpleadoListener listener;

    public EmpleadoAdapter(OnEmpleadoListener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setEmpleados(List<Empleado> nuevos) {
        empleados.clear();
        empleados.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EmpleadoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEmpleadoBinding binding = ItemEmpleadoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new EmpleadoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EmpleadoViewHolder holder, int position) {
        holder.bind(empleados.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return empleados.size();
    }

    static class EmpleadoViewHolder extends RecyclerView.ViewHolder {

        private final ItemEmpleadoBinding binding;

        EmpleadoViewHolder(ItemEmpleadoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Empleado empleado, OnEmpleadoListener listener) {
            binding.txtNombre.setText(empleado.getNombre());
            binding.txtCargo.setText(empleado.getCargo());
            binding.txtCoordenadas.setText(String.format(Locale.getDefault(),
                    "Lat %.5f · Lng %.5f", empleado.getLatitud(), empleado.getLongitud()));

            binding.getRoot().setOnClickListener(v -> listener.onEditar(empleado));
            binding.btnEditar.setOnClickListener(v -> listener.onEditar(empleado));
            binding.btnEliminar.setOnClickListener(v -> listener.onEliminar(empleado));
        }
    }
}
