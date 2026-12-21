package com.tikk.app.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.LongSparseArray;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.tikk.app.data.db.Converters;
import com.tikk.app.data.entities.Plan;
import com.tikk.app.data.entities.PlanMilestone;
import com.tikk.app.data.entities.PlanWithMilestones;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class PlanDao_Impl implements PlanDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Plan> __insertionAdapterOfPlan;

  private final Converters __converters = new Converters();

  private final EntityInsertionAdapter<PlanMilestone> __insertionAdapterOfPlanMilestone;

  private final EntityDeletionOrUpdateAdapter<Plan> __deletionAdapterOfPlan;

  private final EntityDeletionOrUpdateAdapter<PlanMilestone> __deletionAdapterOfPlanMilestone;

  private final EntityDeletionOrUpdateAdapter<Plan> __updateAdapterOfPlan;

  private final EntityDeletionOrUpdateAdapter<PlanMilestone> __updateAdapterOfPlanMilestone;

  public PlanDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPlan = new EntityInsertionAdapter<Plan>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `plans` (`id`,`title`,`iconKey`,`colorHex`,`targetDate`,`notes`,`isAchieved`,`achievedAt`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Plan entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getIconKey());
        statement.bindString(4, entity.getColorHex());
        final Long _tmp = __converters.fromLocalDate(entity.getTargetDate());
        if (_tmp == null) {
          statement.bindNull(5);
        } else {
          statement.bindLong(5, _tmp);
        }
        if (entity.getNotes() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getNotes());
        }
        final int _tmp_1 = entity.isAchieved() ? 1 : 0;
        statement.bindLong(7, _tmp_1);
        if (entity.getAchievedAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getAchievedAt());
        }
        statement.bindLong(9, entity.getCreatedAt());
      }
    };
    this.__insertionAdapterOfPlanMilestone = new EntityInsertionAdapter<PlanMilestone>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `plan_milestones` (`id`,`planId`,`title`,`isDone`,`sortOrder`) VALUES (nullif(?, 0),?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PlanMilestone entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getPlanId());
        statement.bindString(3, entity.getTitle());
        final int _tmp = entity.isDone() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getSortOrder());
      }
    };
    this.__deletionAdapterOfPlan = new EntityDeletionOrUpdateAdapter<Plan>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `plans` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Plan entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__deletionAdapterOfPlanMilestone = new EntityDeletionOrUpdateAdapter<PlanMilestone>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `plan_milestones` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PlanMilestone entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfPlan = new EntityDeletionOrUpdateAdapter<Plan>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `plans` SET `id` = ?,`title` = ?,`iconKey` = ?,`colorHex` = ?,`targetDate` = ?,`notes` = ?,`isAchieved` = ?,`achievedAt` = ?,`createdAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Plan entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getIconKey());
        statement.bindString(4, entity.getColorHex());
        final Long _tmp = __converters.fromLocalDate(entity.getTargetDate());
        if (_tmp == null) {
          statement.bindNull(5);
        } else {
          statement.bindLong(5, _tmp);
        }
        if (entity.getNotes() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getNotes());
        }
        final int _tmp_1 = entity.isAchieved() ? 1 : 0;
        statement.bindLong(7, _tmp_1);
        if (entity.getAchievedAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getAchievedAt());
        }
        statement.bindLong(9, entity.getCreatedAt());
        statement.bindLong(10, entity.getId());
      }
    };
    this.__updateAdapterOfPlanMilestone = new EntityDeletionOrUpdateAdapter<PlanMilestone>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `plan_milestones` SET `id` = ?,`planId` = ?,`title` = ?,`isDone` = ?,`sortOrder` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PlanMilestone entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getPlanId());
        statement.bindString(3, entity.getTitle());
        final int _tmp = entity.isDone() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getSortOrder());
        statement.bindLong(6, entity.getId());
      }
    };
  }

  @Override
  public Object insertPlan(final Plan plan, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfPlan.insertAndReturnId(plan);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertMilestone(final PlanMilestone milestone,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfPlanMilestone.insertAndReturnId(milestone);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deletePlan(final Plan plan, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfPlan.handle(plan);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteMilestone(final PlanMilestone milestone,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfPlanMilestone.handle(milestone);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updatePlan(final Plan plan, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfPlan.handle(plan);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateMilestone(final PlanMilestone milestone,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfPlanMilestone.handle(milestone);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<PlanWithMilestones>> observeAllPlansWithMilestones() {
    final String _sql = "SELECT * FROM plans ORDER BY isAchieved ASC, createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"plan_milestones",
        "plans"}, new Callable<List<PlanWithMilestones>>() {
      @Override
      @NonNull
      public List<PlanWithMilestones> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfIconKey = CursorUtil.getColumnIndexOrThrow(_cursor, "iconKey");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfTargetDate = CursorUtil.getColumnIndexOrThrow(_cursor, "targetDate");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsAchieved = CursorUtil.getColumnIndexOrThrow(_cursor, "isAchieved");
            final int _cursorIndexOfAchievedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "achievedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final LongSparseArray<ArrayList<PlanMilestone>> _collectionMilestones = new LongSparseArray<ArrayList<PlanMilestone>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionMilestones.containsKey(_tmpKey)) {
                _collectionMilestones.put(_tmpKey, new ArrayList<PlanMilestone>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipplanMilestonesAscomTikkAppDataEntitiesPlanMilestone(_collectionMilestones);
            final List<PlanWithMilestones> _result = new ArrayList<PlanWithMilestones>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final PlanWithMilestones _item;
              final Plan _tmpPlan;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpIconKey;
              _tmpIconKey = _cursor.getString(_cursorIndexOfIconKey);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final LocalDate _tmpTargetDate;
              final Long _tmp;
              if (_cursor.isNull(_cursorIndexOfTargetDate)) {
                _tmp = null;
              } else {
                _tmp = _cursor.getLong(_cursorIndexOfTargetDate);
              }
              _tmpTargetDate = __converters.toLocalDate(_tmp);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsAchieved;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsAchieved);
              _tmpIsAchieved = _tmp_1 != 0;
              final Long _tmpAchievedAt;
              if (_cursor.isNull(_cursorIndexOfAchievedAt)) {
                _tmpAchievedAt = null;
              } else {
                _tmpAchievedAt = _cursor.getLong(_cursorIndexOfAchievedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              _tmpPlan = new Plan(_tmpId,_tmpTitle,_tmpIconKey,_tmpColorHex,_tmpTargetDate,_tmpNotes,_tmpIsAchieved,_tmpAchievedAt,_tmpCreatedAt);
              final ArrayList<PlanMilestone> _tmpMilestonesCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpMilestonesCollection = _collectionMilestones.get(_tmpKey_1);
              _item = new PlanWithMilestones(_tmpPlan,_tmpMilestonesCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAllPlansWithMilestones(
      final Continuation<? super List<PlanWithMilestones>> $completion) {
    final String _sql = "SELECT * FROM plans";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<List<PlanWithMilestones>>() {
      @Override
      @NonNull
      public List<PlanWithMilestones> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfIconKey = CursorUtil.getColumnIndexOrThrow(_cursor, "iconKey");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfTargetDate = CursorUtil.getColumnIndexOrThrow(_cursor, "targetDate");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsAchieved = CursorUtil.getColumnIndexOrThrow(_cursor, "isAchieved");
            final int _cursorIndexOfAchievedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "achievedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final LongSparseArray<ArrayList<PlanMilestone>> _collectionMilestones = new LongSparseArray<ArrayList<PlanMilestone>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionMilestones.containsKey(_tmpKey)) {
                _collectionMilestones.put(_tmpKey, new ArrayList<PlanMilestone>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipplanMilestonesAscomTikkAppDataEntitiesPlanMilestone(_collectionMilestones);
            final List<PlanWithMilestones> _result = new ArrayList<PlanWithMilestones>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final PlanWithMilestones _item;
              final Plan _tmpPlan;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpIconKey;
              _tmpIconKey = _cursor.getString(_cursorIndexOfIconKey);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final LocalDate _tmpTargetDate;
              final Long _tmp;
              if (_cursor.isNull(_cursorIndexOfTargetDate)) {
                _tmp = null;
              } else {
                _tmp = _cursor.getLong(_cursorIndexOfTargetDate);
              }
              _tmpTargetDate = __converters.toLocalDate(_tmp);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsAchieved;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsAchieved);
              _tmpIsAchieved = _tmp_1 != 0;
              final Long _tmpAchievedAt;
              if (_cursor.isNull(_cursorIndexOfAchievedAt)) {
                _tmpAchievedAt = null;
              } else {
                _tmpAchievedAt = _cursor.getLong(_cursorIndexOfAchievedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              _tmpPlan = new Plan(_tmpId,_tmpTitle,_tmpIconKey,_tmpColorHex,_tmpTargetDate,_tmpNotes,_tmpIsAchieved,_tmpAchievedAt,_tmpCreatedAt);
              final ArrayList<PlanMilestone> _tmpMilestonesCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpMilestonesCollection = _collectionMilestones.get(_tmpKey_1);
              _item = new PlanWithMilestones(_tmpPlan,_tmpMilestonesCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
            _statement.release();
          }
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getPlanById(final long planId, final Continuation<? super Plan> $completion) {
    final String _sql = "SELECT * FROM plans WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, planId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Plan>() {
      @Override
      @Nullable
      public Plan call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIconKey = CursorUtil.getColumnIndexOrThrow(_cursor, "iconKey");
          final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
          final int _cursorIndexOfTargetDate = CursorUtil.getColumnIndexOrThrow(_cursor, "targetDate");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfIsAchieved = CursorUtil.getColumnIndexOrThrow(_cursor, "isAchieved");
          final int _cursorIndexOfAchievedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "achievedAt");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final Plan _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpIconKey;
            _tmpIconKey = _cursor.getString(_cursorIndexOfIconKey);
            final String _tmpColorHex;
            _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
            final LocalDate _tmpTargetDate;
            final Long _tmp;
            if (_cursor.isNull(_cursorIndexOfTargetDate)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getLong(_cursorIndexOfTargetDate);
            }
            _tmpTargetDate = __converters.toLocalDate(_tmp);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            final boolean _tmpIsAchieved;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsAchieved);
            _tmpIsAchieved = _tmp_1 != 0;
            final Long _tmpAchievedAt;
            if (_cursor.isNull(_cursorIndexOfAchievedAt)) {
              _tmpAchievedAt = null;
            } else {
              _tmpAchievedAt = _cursor.getLong(_cursorIndexOfAchievedAt);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new Plan(_tmpId,_tmpTitle,_tmpIconKey,_tmpColorHex,_tmpTargetDate,_tmpNotes,_tmpIsAchieved,_tmpAchievedAt,_tmpCreatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getMaxMilestoneOrder(final long planId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT MAX(sortOrder) FROM plan_milestones WHERE planId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, planId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @Nullable
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final Integer _tmp;
            if (_cursor.isNull(0)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getInt(0);
            }
            _result = _tmp;
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getMilestonesForPlan(final long planId,
      final Continuation<? super List<PlanMilestone>> $completion) {
    final String _sql = "SELECT * FROM plan_milestones WHERE planId = ? ORDER BY sortOrder ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, planId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PlanMilestone>>() {
      @Override
      @NonNull
      public List<PlanMilestone> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final List<PlanMilestone> _result = new ArrayList<PlanMilestone>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PlanMilestone _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpPlanId;
            _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsDone;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDone);
            _tmpIsDone = _tmp != 0;
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _item = new PlanMilestone(_tmpId,_tmpPlanId,_tmpTitle,_tmpIsDone,_tmpSortOrder);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getMilestoneById(final long milestoneId,
      final Continuation<? super PlanMilestone> $completion) {
    final String _sql = "SELECT * FROM plan_milestones WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, milestoneId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<PlanMilestone>() {
      @Override
      @Nullable
      public PlanMilestone call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final PlanMilestone _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpPlanId;
            _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsDone;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDone);
            _tmpIsDone = _tmp != 0;
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            _result = new PlanMilestone(_tmpId,_tmpPlanId,_tmpTitle,_tmpIsDone,_tmpSortOrder);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipplanMilestonesAscomTikkAppDataEntitiesPlanMilestone(
      @NonNull final LongSparseArray<ArrayList<PlanMilestone>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshipplanMilestonesAscomTikkAppDataEntitiesPlanMilestone(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `id`,`planId`,`title`,`isDone`,`sortOrder` FROM `plan_milestones` WHERE `planId` IN (");
    final int _inputSize = _map.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _stmt = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (int i = 0; i < _map.size(); i++) {
      final long _item = _map.keyAt(i);
      _stmt.bindLong(_argIndex, _item);
      _argIndex++;
    }
    final Cursor _cursor = DBUtil.query(__db, _stmt, false, null);
    try {
      final int _itemKeyIndex = CursorUtil.getColumnIndex(_cursor, "planId");
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfPlanId = 1;
      final int _cursorIndexOfTitle = 2;
      final int _cursorIndexOfIsDone = 3;
      final int _cursorIndexOfSortOrder = 4;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<PlanMilestone> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final PlanMilestone _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final long _tmpPlanId;
          _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
          final String _tmpTitle;
          _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
          final boolean _tmpIsDone;
          final int _tmp;
          _tmp = _cursor.getInt(_cursorIndexOfIsDone);
          _tmpIsDone = _tmp != 0;
          final int _tmpSortOrder;
          _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
          _item_1 = new PlanMilestone(_tmpId,_tmpPlanId,_tmpTitle,_tmpIsDone,_tmpSortOrder);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
