package edu.campus.shuxun.mapper;

import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.vo.Views.*;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.ibatis.annotations.*;

public interface BusinessMapper {
  @Select("SELECT 1")
  int ping();

  @Select("SELECT * FROM sys_user WHERE id=#{id} FOR UPDATE")
  User lockUser(Long id);

  @Select("SELECT * FROM book WHERE id=#{id} FOR UPDATE")
  Book lockBook(Long id);

  @Select("SELECT * FROM reservation WHERE id=#{id} FOR UPDATE")
  Reservation lockReservation(Long id);

  @Select(
      "SELECT * FROM book_copy WHERE book_id=#{id} AND status='AVAILABLE' ORDER BY id LIMIT 1 FOR"
          + " UPDATE SKIP LOCKED")
  BookCopy allocateCopy(Long id);

  @Update("UPDATE book_copy SET status=#{next} WHERE id=#{id} AND status=#{expected}")
  int changeCopy(
      @Param("id") Long id, @Param("expected") String expected, @Param("next") String next);

  @Select(
      "SELECT id FROM reservation WHERE status='READY' AND pickup_deadline<=#{now} ORDER BY id"
          + " LIMIT 100")
  List<Long> expired(LocalDateTime now);

  List<BookView> books(
      @Param("q") String q,
      @Param("categoryId") Long categoryId,
      @Param("kind") String kind,
      @Param("courseId") Long courseId,
      @Param("includeDisabled") boolean includeDisabled,
      @Param("offset") int offset,
      @Param("size") int size);

  long bookCount(
      @Param("q") String q,
      @Param("categoryId") Long categoryId,
      @Param("kind") String kind,
      @Param("courseId") Long courseId,
      @Param("includeDisabled") boolean includeDisabled);

  BookView book(Long id);

  // owner 由服务端根据当前身份填入，分页和计数使用同一组筛选条件。
  record ReservationQuery(
      Long owner,
      String status,
      String q,
      boolean overdue,
      boolean unresolved,
      LocalDateTime now,
      int offset,
      int size) {}

  List<ReservationView> reservations(ReservationQuery query);

  long reservationCount(ReservationQuery query);

  QueueSummary summary(@Param("owner") Long owner, @Param("now") LocalDateTime now);

  long overdueCount(@Param("owner") Long owner, @Param("now") LocalDateTime now);

  record KindCounts(String kind, long loans, long stock) {}

  List<KindCounts> countsByKind(
      @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

  ReservationView reservation(@Param("id") Long id, @Param("now") LocalDateTime now);

  @Select(
      "SELECT DATE(borrowed_at) AS day,COUNT(*) AS count FROM borrow_record WHERE"
          + " borrowed_at>=#{start} AND borrowed_at<#{end} GROUP BY DATE(borrowed_at) ORDER BY day")
  List<Map<String, Object>> trend(
      @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

  @Select(
      "SELECT b.id,b.title,COUNT(*) AS borrowCount FROM borrow_record br JOIN book_copy c ON"
          + " c.id=br.copy_id JOIN book b ON b.id=c.book_id WHERE br.borrowed_at>=#{start} AND"
          + " br.borrowed_at<#{end} GROUP BY b.id,b.title ORDER BY borrowCount DESC,b.id LIMIT 10")
  List<Map<String, Object>> popular(
      @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
