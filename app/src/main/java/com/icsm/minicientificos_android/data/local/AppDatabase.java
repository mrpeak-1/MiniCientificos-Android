package com.icsm.minicientificos_android.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.data.local.dao.CartDao;
import com.icsm.minicientificos_android.data.local.dao.ContactoDao;
import com.icsm.minicientificos_android.data.local.dao.PedidoDao;
import com.icsm.minicientificos_android.data.local.dao.ProductoDao;
import com.icsm.minicientificos_android.data.local.dao.TallerDao;
import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;
import com.icsm.minicientificos_android.data.local.entity.BusquedaRecienteEntity;
import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;
import com.icsm.minicientificos_android.data.local.entity.ContactoPendienteEntity;
import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.data.local.entity.TallerEntity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                CartItemEntity.class,
                PedidoHistorialEntity.class,
                ProductoEntity.class,
                BusquedaRecienteEntity.class,
                TallerEntity.class,
                AgendaTallerEntity.class,
                ContactoPendienteEntity.class
        },
        version = 3,
        exportSchema = false
)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "minicientificos_db";
    private static volatile AppDatabase INSTANCE;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(4);

    public abstract CartDao cartDao();

    public abstract PedidoDao pedidoDao();

    public abstract ProductoDao productoDao();

    public abstract TallerDao tallerDao();

    public abstract ContactoDao contactoDao();

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    public static void init(final Context context) {
        if (context == null) return;
        getInstance(context.getApplicationContext());
        CartManager.getInstance().init(context.getApplicationContext());
    }
}
