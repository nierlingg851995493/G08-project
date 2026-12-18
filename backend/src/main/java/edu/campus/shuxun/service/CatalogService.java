package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import edu.campus.shuxun.security.CurrentUser;
import edu.campus.shuxun.vo.Views.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogService {
  private final BookMapper books;
  private final BookCopyMapper copies;
  private final CategoryMapper categories;
  private final CourseMapper courses;
  private final CourseBookMapper links;
  private final BusinessMapper business;
  private final AuditService audit;

  @Transactional(readOnly = true)
  public PageView<BookView> list(String q, Long cat, String kind, Long course, int page, int size) {
    boolean all = !CurrentUser.student();
    return new PageView<>(
        business.bookCount(q, cat, kind, course, all),
        page,
        size,
        business.books(q, cat, kind, course, all, (page - 1) * size, size));
  }

  public BookView detail(Long id) {
    BookView b = business.book(id);
    if (b == null || (!b.getEnabled() && CurrentUser.student())) throw BizException.notFound();
    return b;
  }

  @Transactional
  public Book create(BookInput d) {
    Book b = new Book();
    BeanUtils.copyProperties(d, b);
    b.setEnabled(true);
    books.insert(b);
    audit.operation(CurrentUser.id(), "CREATE_BOOK", "book", b.getId(), "新增书目");
    return b;
  }

  @Transactional
  public Book update(Long id, BookInput d) {
    Book b = business.lockBook(id);
    if (b == null) throw BizException.notFound();
    if ("GENERAL".equals(d.kind())
        && links.selectCount(new QueryWrapper<CourseBook>().eq("book_id", id)) > 0) {
      throw BizException.conflict("该教材仍关联课程，请先解除关联再修改类型");
    }
    BeanUtils.copyProperties(d, b);
    books.updateById(b);
    audit.operation(CurrentUser.id(), "UPDATE_BOOK", "book", id, "修改书目");
    return b;
  }

  @Transactional
  public void enabled(Long id, boolean enabled) {
    Book b = business.lockBook(id);
    if (b == null) throw BizException.notFound();
    b.setEnabled(enabled);
    books.updateById(b);
    audit.operation(
        CurrentUser.id(), "BOOK_ENABLED", "book", id, enabled ? "书目上架" : "书目下架，已通过的借阅继续履行");
  }

  public List<BookCopy> copies(Long id) {
    detail(id);
    return copies.selectList(new QueryWrapper<BookCopy>().eq("book_id", id).orderByAsc("id"));
  }

  @Transactional
  public BookCopy addCopy(Long id, CopyInput d) {
    if (business.lockBook(id) == null) throw BizException.notFound();
    BookCopy c = new BookCopy();
    c.setBookId(id);
    c.setBarcode(d.barcode());
    c.setLocation(d.location());
    c.setStatus("AVAILABLE");
    copies.insert(c);
    audit.operation(CurrentUser.id(), "ADD_COPY", "copy", c.getId(), "新增馆藏副本");
    return c;
  }

  @Transactional
  public void retire(Long id) {
    if (business.changeCopy(id, "AVAILABLE", "RETIRED") != 1)
      throw BizException.conflict("仅可报废空闲可借副本");
    audit.operation(CurrentUser.id(), "RETIRE_COPY", "copy", id, "副本退出流通");
  }

  @Transactional
  public void repaired(Long id) {
    if (business.changeCopy(id, "REPAIR", "AVAILABLE") != 1)
      throw BizException.conflict("副本不处于维修状态");
    audit.operation(CurrentUser.id(), "REPAIR_COMPLETE", "copy", id, "维修完成，恢复可借");
  }

  public List<Category> categories() {
    return categories.selectList(new QueryWrapper<Category>().orderByAsc("id"));
  }

  @Transactional
  public Category addCategory(CategoryInput d) {
    Category c = new Category();
    c.setName(d.name());
    categories.insert(c);
    audit.operation(CurrentUser.id(), "CREATE_CATEGORY", "category", c.getId(), "新增分类");
    return c;
  }

  @Transactional
  public void updateCategory(Long id, CategoryInput d) {
    Category c = categories.selectById(id);
    if (c == null) throw BizException.notFound();
    c.setName(d.name());
    categories.updateById(c);
    audit.operation(CurrentUser.id(), "UPDATE_CATEGORY", "category", id, "修改分类");
  }

  public List<Course> courses() {
    return courses.selectList(new QueryWrapper<Course>().orderByAsc("id"));
  }

  @Transactional
  public Course addCourse(CourseInput d) {
    Course c = new Course();
    BeanUtils.copyProperties(d, c);
    courses.insert(c);
    audit.operation(CurrentUser.id(), "CREATE_COURSE", "course", c.getId(), "新增课程");
    return c;
  }

  @Transactional
  public void link(Long courseId, Long bookId) {
    Book b = business.lockBook(bookId);
    if (b == null || courses.selectById(courseId) == null) throw BizException.notFound();
    if (!"TEXTBOOK".equals(b.getKind())) throw BizException.conflict("课程只关联教材类型书目");
    CourseBook l = new CourseBook();
    l.setCourseId(courseId);
    l.setBookId(bookId);
    links.insert(l);
    audit.operation(CurrentUser.id(), "LINK_TEXTBOOK", "course", courseId, "关联教材 " + bookId);
  }

  @Transactional
  public void unlink(Long courseId, Long bookId) {
    if (links.delete(new QueryWrapper<CourseBook>().eq("course_id", courseId).eq("book_id", bookId))
        == 0) throw BizException.notFound();
    audit.operation(CurrentUser.id(), "UNLINK_TEXTBOOK", "course", courseId, "解除教材关联 " + bookId);
  }
}
