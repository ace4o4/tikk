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
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.tikk.app.data.db.Converters;
import com.tikk.app.data.entities.Subtask;
import com.tikk.app.data.entities.Task;
import com.tikk.app.data.entities.TaskWithSubtasks;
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
public final class TaskDao_Impl implements TaskDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Task> __insertionAdapterOfTask;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<Task> __deletionAdapterOfTask;

  private final EntityDeletionOrUpdateAdapter<Task> __updateAdapterOfTask;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteCompletedInList;

  private final SharedSQLiteStatement __preparedStmtOfDeleteCompletedInToday;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public TaskDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTask = new EntityInsertionAdapter<Task>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `tasks` (`id`,`listId`,`title`,`notes`,`isDone`,`completedAt`,`dueDate`,`reminderAt`,`priority`,`sortOrder`,`createdAt`,`planId`,`milestoneId`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Task entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getListId());
        statement.bindString(3, entity.getTitle());
        if (entity.getNotes() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getNotes());
        }
        final int _tmp = entity.isDone() ? 1 : 0;
        statement.bindLong(5, _tmp);
        if (entity.getCompletedAt() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getCompletedAt());
        }
        final Long _tmp_1 = __converters.fromLocalDate(entity.getDueDate());
        if (_tmp_1 == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, _tmp_1);
        }
        if (entity.getReminderAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getReminderAt());
        }
        statement.bindLong(9, entity.getPriority());
        statement.bindLong(10, entity.getSortOrder());
        statement.bindLong(11, entity.getCreatedAt());
        if (entity.getPlanId() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getPlanId());
        }
        if (entity.getMilestoneId() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getMilestoneId());
        }
      }
    };
    this.__deletionAdapterOfTask = new EntityDeletionOrUpdateAdapter<Task>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `tasks` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Task entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfTask = new EntityDeletionOrUpdateAdapter<Task>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `tasks` SET `id` = ?,`listId` = ?,`title` = ?,`notes` = ?,`isDone` = ?,`completedAt` = ?,`dueDate` = ?,`reminderAt` = ?,`priority` = ?,`sortOrder` = ?,`createdAt` = ?,`planId` = ?,`milestoneId` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Task entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getListId());
        statement.bindString(3, entity.getTitle());
        if (entity.getNotes() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getNotes());
        }
        final int _tmp = entity.isDone() ? 1 : 0;
        statement.bindLong(5, _tmp);
        if (entity.getCompletedAt() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getCompletedAt());
        }
        final Long _tmp_1 = __converters.fromLocalDate(entity.getDueDate());
        if (_tmp_1 == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, _tmp_1);
        }
        if (entity.getReminderAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getReminderAt());
        }
        statement.bindLong(9, entity.getPriority());
        statement.bindLong(10, entity.getSortOrder());
        statement.bindLong(11, entity.getCreatedAt());
        if (entity.getPlanId() == null) {
          statement.bindNull(12);
        } else {
          statement.bindLong(12, entity.getPlanId());
        }
        if (entity.getMilestoneId() == null) {
          statement.bindNull(13);
        } else {
          statement.bindLong(13, entity.getMilestoneId());
        }
        statement.bindLong(14, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tasks WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteCompletedInList = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tasks WHERE listId = ? AND isDone = 1";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteCompletedInToday = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tasks WHERE (listId = ? OR dueDate = ?) AND isDone = 1";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tasks";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final Task task, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfTask.insertAndReturnId(task);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<Task> tasks, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfTask.insert(tasks);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Task task, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfTask.handle(task);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final Task task, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTask.handle(task);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateAll(final List<Task> tasks, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTask.handleMultiple(tasks);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long taskId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, taskId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteCompletedInList(final long listId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteCompletedInList.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, listId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteCompletedInList.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteCompletedInToday(final long todayListId, final LocalDate today,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteCompletedInToday.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, todayListId);
        _argIndex = 2;
        final Long _tmp = __converters.fromLocalDate(today);
        if (_tmp == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindLong(_argIndex, _tmp);
        }
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteCompletedInToday.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TaskWithSubtasks>> observeAllWithSubtasks() {
    final String _sql = "SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"subtasks",
        "tasks"}, new Callable<List<TaskWithSubtasks>>() {
      @Override
      @NonNull
      public List<TaskWithSubtasks> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
            final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
            final LongSparseArray<ArrayList<Subtask>> _collectionSubtasks = new LongSparseArray<ArrayList<Subtask>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionSubtasks.containsKey(_tmpKey)) {
                _collectionSubtasks.put(_tmpKey, new ArrayList<Subtask>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(_collectionSubtasks);
            final List<TaskWithSubtasks> _result = new ArrayList<TaskWithSubtasks>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithSubtasks _item;
              final Task _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final long _tmpListId;
              _tmpListId = _cursor.getLong(_cursorIndexOfListId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsDone;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsDone);
              _tmpIsDone = _tmp != 0;
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final LocalDate _tmpDueDate;
              final Long _tmp_1;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmp_1 = null;
              } else {
                _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
              }
              _tmpDueDate = __converters.toLocalDate(_tmp_1);
              final Long _tmpReminderAt;
              if (_cursor.isNull(_cursorIndexOfReminderAt)) {
                _tmpReminderAt = null;
              } else {
                _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
              }
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final Long _tmpPlanId;
              if (_cursor.isNull(_cursorIndexOfPlanId)) {
                _tmpPlanId = null;
              } else {
                _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
              }
              final Long _tmpMilestoneId;
              if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
                _tmpMilestoneId = null;
              } else {
                _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
              }
              _tmpTask = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
              final ArrayList<Subtask> _tmpSubtasksCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpSubtasksCollection = _collectionSubtasks.get(_tmpKey_1);
              _item = new TaskWithSubtasks(_tmpTask,_tmpSubtasksCollection);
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
  public Object getAllWithSubtasks(final Continuation<? super List<TaskWithSubtasks>> $completion) {
    final String _sql = "SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<List<TaskWithSubtasks>>() {
      @Override
      @NonNull
      public List<TaskWithSubtasks> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
            final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
            final LongSparseArray<ArrayList<Subtask>> _collectionSubtasks = new LongSparseArray<ArrayList<Subtask>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionSubtasks.containsKey(_tmpKey)) {
                _collectionSubtasks.put(_tmpKey, new ArrayList<Subtask>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(_collectionSubtasks);
            final List<TaskWithSubtasks> _result = new ArrayList<TaskWithSubtasks>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final TaskWithSubtasks _item;
              final Task _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final long _tmpListId;
              _tmpListId = _cursor.getLong(_cursorIndexOfListId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsDone;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsDone);
              _tmpIsDone = _tmp != 0;
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final LocalDate _tmpDueDate;
              final Long _tmp_1;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmp_1 = null;
              } else {
                _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
              }
              _tmpDueDate = __converters.toLocalDate(_tmp_1);
              final Long _tmpReminderAt;
              if (_cursor.isNull(_cursorIndexOfReminderAt)) {
                _tmpReminderAt = null;
              } else {
                _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
              }
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final Long _tmpPlanId;
              if (_cursor.isNull(_cursorIndexOfPlanId)) {
                _tmpPlanId = null;
              } else {
                _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
              }
              final Long _tmpMilestoneId;
              if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
                _tmpMilestoneId = null;
              } else {
                _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
              }
              _tmpTask = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
              final ArrayList<Subtask> _tmpSubtasksCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpSubtasksCollection = _collectionSubtasks.get(_tmpKey_1);
              _item = new TaskWithSubtasks(_tmpTask,_tmpSubtasksCollection);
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
  public Flow<TaskWithSubtasks> observeByIdWithSubtasks(final long taskId) {
    final String _sql = "SELECT * FROM tasks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, taskId);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"subtasks",
        "tasks"}, new Callable<TaskWithSubtasks>() {
      @Override
      @Nullable
      public TaskWithSubtasks call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
            final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
            final LongSparseArray<ArrayList<Subtask>> _collectionSubtasks = new LongSparseArray<ArrayList<Subtask>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionSubtasks.containsKey(_tmpKey)) {
                _collectionSubtasks.put(_tmpKey, new ArrayList<Subtask>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(_collectionSubtasks);
            final TaskWithSubtasks _result;
            if (_cursor.moveToFirst()) {
              final Task _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final long _tmpListId;
              _tmpListId = _cursor.getLong(_cursorIndexOfListId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsDone;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsDone);
              _tmpIsDone = _tmp != 0;
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final LocalDate _tmpDueDate;
              final Long _tmp_1;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmp_1 = null;
              } else {
                _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
              }
              _tmpDueDate = __converters.toLocalDate(_tmp_1);
              final Long _tmpReminderAt;
              if (_cursor.isNull(_cursorIndexOfReminderAt)) {
                _tmpReminderAt = null;
              } else {
                _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
              }
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final Long _tmpPlanId;
              if (_cursor.isNull(_cursorIndexOfPlanId)) {
                _tmpPlanId = null;
              } else {
                _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
              }
              final Long _tmpMilestoneId;
              if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
                _tmpMilestoneId = null;
              } else {
                _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
              }
              _tmpTask = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
              final ArrayList<Subtask> _tmpSubtasksCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpSubtasksCollection = _collectionSubtasks.get(_tmpKey_1);
              _result = new TaskWithSubtasks(_tmpTask,_tmpSubtasksCollection);
            } else {
              _result = null;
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
  public Object getByIdWithSubtasks(final long taskId,
      final Continuation<? super TaskWithSubtasks> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, taskId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<TaskWithSubtasks>() {
      @Override
      @Nullable
      public TaskWithSubtasks call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
            final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
            final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
            final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
            final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
            final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
            final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
            final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
            final LongSparseArray<ArrayList<Subtask>> _collectionSubtasks = new LongSparseArray<ArrayList<Subtask>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionSubtasks.containsKey(_tmpKey)) {
                _collectionSubtasks.put(_tmpKey, new ArrayList<Subtask>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(_collectionSubtasks);
            final TaskWithSubtasks _result;
            if (_cursor.moveToFirst()) {
              final Task _tmpTask;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final long _tmpListId;
              _tmpListId = _cursor.getLong(_cursorIndexOfListId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpNotes;
              if (_cursor.isNull(_cursorIndexOfNotes)) {
                _tmpNotes = null;
              } else {
                _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
              }
              final boolean _tmpIsDone;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsDone);
              _tmpIsDone = _tmp != 0;
              final Long _tmpCompletedAt;
              if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
                _tmpCompletedAt = null;
              } else {
                _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
              }
              final LocalDate _tmpDueDate;
              final Long _tmp_1;
              if (_cursor.isNull(_cursorIndexOfDueDate)) {
                _tmp_1 = null;
              } else {
                _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
              }
              _tmpDueDate = __converters.toLocalDate(_tmp_1);
              final Long _tmpReminderAt;
              if (_cursor.isNull(_cursorIndexOfReminderAt)) {
                _tmpReminderAt = null;
              } else {
                _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
              }
              final int _tmpPriority;
              _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
              final int _tmpSortOrder;
              _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final Long _tmpPlanId;
              if (_cursor.isNull(_cursorIndexOfPlanId)) {
                _tmpPlanId = null;
              } else {
                _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
              }
              final Long _tmpMilestoneId;
              if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
                _tmpMilestoneId = null;
              } else {
                _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
              }
              _tmpTask = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
              final ArrayList<Subtask> _tmpSubtasksCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpSubtasksCollection = _collectionSubtasks.get(_tmpKey_1);
              _result = new TaskWithSubtasks(_tmpTask,_tmpSubtasksCollection);
            } else {
              _result = null;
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
  public Object getById(final long taskId, final Continuation<? super Task> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, taskId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Task>() {
      @Override
      @Nullable
      public Task call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
          final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
          final Task _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpListId;
            _tmpListId = _cursor.getLong(_cursorIndexOfListId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            final boolean _tmpIsDone;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDone);
            _tmpIsDone = _tmp != 0;
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final LocalDate _tmpDueDate;
            final Long _tmp_1;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
            }
            _tmpDueDate = __converters.toLocalDate(_tmp_1);
            final Long _tmpReminderAt;
            if (_cursor.isNull(_cursorIndexOfReminderAt)) {
              _tmpReminderAt = null;
            } else {
              _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
            }
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpPlanId;
            if (_cursor.isNull(_cursorIndexOfPlanId)) {
              _tmpPlanId = null;
            } else {
              _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
            }
            final Long _tmpMilestoneId;
            if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
              _tmpMilestoneId = null;
            } else {
              _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
            }
            _result = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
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
  public Object getPendingReminders(final long now,
      final Continuation<? super List<Task>> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE reminderAt IS NOT NULL AND reminderAt > ? AND isDone = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, now);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Task>>() {
      @Override
      @NonNull
      public List<Task> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
          final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
          final List<Task> _result = new ArrayList<Task>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Task _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpListId;
            _tmpListId = _cursor.getLong(_cursorIndexOfListId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            final boolean _tmpIsDone;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDone);
            _tmpIsDone = _tmp != 0;
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final LocalDate _tmpDueDate;
            final Long _tmp_1;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmp_1 = null;
            } else {
              _tmp_1 = _cursor.getLong(_cursorIndexOfDueDate);
            }
            _tmpDueDate = __converters.toLocalDate(_tmp_1);
            final Long _tmpReminderAt;
            if (_cursor.isNull(_cursorIndexOfReminderAt)) {
              _tmpReminderAt = null;
            } else {
              _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
            }
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpPlanId;
            if (_cursor.isNull(_cursorIndexOfPlanId)) {
              _tmpPlanId = null;
            } else {
              _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
            }
            final Long _tmpMilestoneId;
            if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
              _tmpMilestoneId = null;
            } else {
              _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
            }
            _item = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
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
  public Object getMaxSortOrder(final long listId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT MAX(sortOrder) FROM tasks WHERE listId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, listId);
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
  public Flow<Integer> observeTotalCompletedCount() {
    final String _sql = "SELECT COUNT(*) FROM tasks WHERE isDone = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tasks"}, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getTopOpenTodayTasks(final long todayListId, final LocalDate today, final int limit,
      final Continuation<? super List<Task>> $completion) {
    final String _sql = "SELECT * FROM tasks WHERE isDone = 0 AND (listId = ? OR dueDate = ?) ORDER BY sortOrder ASC, id ASC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, todayListId);
    _argIndex = 2;
    final Long _tmp = __converters.fromLocalDate(today);
    if (_tmp == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindLong(_argIndex, _tmp);
    }
    _argIndex = 3;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Task>>() {
      @Override
      @NonNull
      public List<Task> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfListId = CursorUtil.getColumnIndexOrThrow(_cursor, "listId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfNotes = CursorUtil.getColumnIndexOrThrow(_cursor, "notes");
          final int _cursorIndexOfIsDone = CursorUtil.getColumnIndexOrThrow(_cursor, "isDone");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final int _cursorIndexOfDueDate = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDate");
          final int _cursorIndexOfReminderAt = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderAt");
          final int _cursorIndexOfPriority = CursorUtil.getColumnIndexOrThrow(_cursor, "priority");
          final int _cursorIndexOfSortOrder = CursorUtil.getColumnIndexOrThrow(_cursor, "sortOrder");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfPlanId = CursorUtil.getColumnIndexOrThrow(_cursor, "planId");
          final int _cursorIndexOfMilestoneId = CursorUtil.getColumnIndexOrThrow(_cursor, "milestoneId");
          final List<Task> _result = new ArrayList<Task>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Task _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpListId;
            _tmpListId = _cursor.getLong(_cursorIndexOfListId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpNotes;
            if (_cursor.isNull(_cursorIndexOfNotes)) {
              _tmpNotes = null;
            } else {
              _tmpNotes = _cursor.getString(_cursorIndexOfNotes);
            }
            final boolean _tmpIsDone;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsDone);
            _tmpIsDone = _tmp_1 != 0;
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            final LocalDate _tmpDueDate;
            final Long _tmp_2;
            if (_cursor.isNull(_cursorIndexOfDueDate)) {
              _tmp_2 = null;
            } else {
              _tmp_2 = _cursor.getLong(_cursorIndexOfDueDate);
            }
            _tmpDueDate = __converters.toLocalDate(_tmp_2);
            final Long _tmpReminderAt;
            if (_cursor.isNull(_cursorIndexOfReminderAt)) {
              _tmpReminderAt = null;
            } else {
              _tmpReminderAt = _cursor.getLong(_cursorIndexOfReminderAt);
            }
            final int _tmpPriority;
            _tmpPriority = _cursor.getInt(_cursorIndexOfPriority);
            final int _tmpSortOrder;
            _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final Long _tmpPlanId;
            if (_cursor.isNull(_cursorIndexOfPlanId)) {
              _tmpPlanId = null;
            } else {
              _tmpPlanId = _cursor.getLong(_cursorIndexOfPlanId);
            }
            final Long _tmpMilestoneId;
            if (_cursor.isNull(_cursorIndexOfMilestoneId)) {
              _tmpMilestoneId = null;
            } else {
              _tmpMilestoneId = _cursor.getLong(_cursorIndexOfMilestoneId);
            }
            _item = new Task(_tmpId,_tmpListId,_tmpTitle,_tmpNotes,_tmpIsDone,_tmpCompletedAt,_tmpDueDate,_tmpReminderAt,_tmpPriority,_tmpSortOrder,_tmpCreatedAt,_tmpPlanId,_tmpMilestoneId);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(
      @NonNull final LongSparseArray<ArrayList<Subtask>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshipsubtasksAscomTikkAppDataEntitiesSubtask(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `id`,`taskId`,`title`,`isDone`,`sortOrder` FROM `subtasks` WHERE `taskId` IN (");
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
      final int _itemKeyIndex = CursorUtil.getColumnIndex(_cursor, "taskId");
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfTaskId = 1;
      final int _cursorIndexOfTitle = 2;
      final int _cursorIndexOfIsDone = 3;
      final int _cursorIndexOfSortOrder = 4;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<Subtask> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final Subtask _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final long _tmpTaskId;
          _tmpTaskId = _cursor.getLong(_cursorIndexOfTaskId);
          final String _tmpTitle;
          _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
          final boolean _tmpIsDone;
          final int _tmp;
          _tmp = _cursor.getInt(_cursorIndexOfIsDone);
          _tmpIsDone = _tmp != 0;
          final int _tmpSortOrder;
          _tmpSortOrder = _cursor.getInt(_cursorIndexOfSortOrder);
          _item_1 = new Subtask(_tmpId,_tmpTaskId,_tmpTitle,_tmpIsDone,_tmpSortOrder);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
