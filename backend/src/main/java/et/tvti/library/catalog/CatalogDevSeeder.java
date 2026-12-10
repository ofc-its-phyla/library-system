package et.tvti.library.catalog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dev-only catalog data (CLAUDE.md section 16): 12 categories, 300 books, about 600 copies. A fixed
 * random seed gives every teammate exactly the same data. Runs only when the catalog is empty.
 */
@Slf4j
@Component
@Profile("dev")
@Order(2)
@RequiredArgsConstructor
public class CatalogDevSeeder implements ApplicationRunner {

  static final long SEED = 20261210L;
  static final int BOOKS = 300;

  private record Subject(String category, String shelfPrefix, List<String> topics) {}

  private static final List<Subject> SUBJECTS =
      List.of(
          new Subject(
              "Electrical & Electronics",
              "A",
              List.of(
                  "Electrical Circuits",
                  "Power Systems",
                  "Digital Electronics",
                  "Electrical Machines",
                  "Electrical Installation",
                  "Control Systems")),
          new Subject(
              "ICT",
              "B",
              List.of(
                  "Computer Networks",
                  "Database Systems",
                  "Web Development",
                  "Java Programming",
                  "Operating Systems",
                  "Cyber Security")),
          new Subject(
              "Manufacturing",
              "C",
              List.of(
                  "Machining Technology",
                  "Welding and Fabrication",
                  "CNC Programming",
                  "Quality Control",
                  "Production Planning")),
          new Subject(
              "Automotive",
              "D",
              List.of(
                  "Automotive Engines",
                  "Vehicle Electrical Systems",
                  "Diesel Engines",
                  "Automotive Maintenance",
                  "Hybrid Vehicles")),
          new Subject(
              "Construction",
              "E",
              List.of(
                  "Building Construction",
                  "Surveying",
                  "Concrete Technology",
                  "Construction Drawing",
                  "Plumbing and Sanitation")),
          new Subject(
              "Mechanical",
              "F",
              List.of(
                  "Engineering Mechanics",
                  "Thermodynamics",
                  "Fluid Mechanics",
                  "Machine Design",
                  "Hydraulics and Pneumatics")),
          new Subject(
              "Textile & Garment",
              "G",
              List.of("Textile Fibres", "Garment Construction", "Pattern Making", "Fabric Dyeing")),
          new Subject(
              "Food Technology",
              "H",
              List.of("Food Processing", "Food Safety", "Food Microbiology", "Dairy Technology")),
          new Subject(
              "Business & Management",
              "J",
              List.of(
                  "Entrepreneurship",
                  "Project Management",
                  "Accounting",
                  "Marketing",
                  "Human Resource Management")),
          new Subject(
              "Mathematics",
              "K",
              List.of(
                  "Calculus",
                  "Linear Algebra",
                  "Statistics",
                  "Technical Mathematics",
                  "Numerical Methods")),
          new Subject(
              "Physics & Science",
              "L",
              List.of(
                  "General Physics",
                  "Applied Chemistry",
                  "Engineering Materials",
                  "Environmental Science")),
          new Subject(
              "Languages & Communication",
              "M",
              List.of(
                  "Technical English",
                  "Communication Skills",
                  "Report Writing",
                  "Amharic Grammar")));

  private static final List<String> PREFIXES =
      List.of(
          "Introduction to",
          "Fundamentals of",
          "Principles of",
          "Practical",
          "Applied",
          "Handbook of",
          "Basic",
          "Modern",
          "A Workshop Guide to");

  private static final List<String> FIRST_NAMES =
      List.of(
          "Abebe",
          "Almaz",
          "Bekele",
          "Hana",
          "Dawit",
          "Meron",
          "Tesfaye",
          "Selam",
          "Yonas",
          "Mekdes",
          "Getachew",
          "Liya",
          "John",
          "Maria",
          "David",
          "Sarah",
          "Robert",
          "Anna",
          "Michael",
          "Linda",
          "Rajesh",
          "Wei",
          "Ahmed",
          "Grace");

  private static final List<String> LAST_NAMES =
      List.of(
          "Tadesse",
          "Haile",
          "Girma",
          "Kebede",
          "Alemu",
          "Wolde",
          "Mengistu",
          "Desta",
          "Smith",
          "Johnson",
          "Brown",
          "Miller",
          "Kumar",
          "Chen",
          "Hassan",
          "Okafor",
          "Garcia",
          "Müller",
          "Taylor",
          "Mekonnen");

  private static final List<String> PUBLISHERS =
      List.of(
          "Addis Ababa University Press",
          "Pearson",
          "McGraw-Hill",
          "Wiley",
          "Oxford University Press",
          "Cambridge University Press",
          "Mega Publishing",
          "Springer",
          "Cengage",
          "TVTI Press");

  private final CategoryRepository categories;
  private final AuthorRepository authors;
  private final BookRepository books;
  private final BookCopyRepository copies;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (books.count() > 0 || categories.count() > 0) {
      return;
    }
    Random random = new Random(SEED);

    List<Category> savedCategories = new ArrayList<>();
    for (Subject s : SUBJECTS) {
      savedCategories.add(categories.save(new Category(s.category())));
    }

    List<Author> authorPool = new ArrayList<>();
    Set<String> names = new LinkedHashSet<>();
    while (names.size() < 120) {
      names.add(pick(random, FIRST_NAMES) + " " + pick(random, LAST_NAMES));
    }
    for (String name : names) {
      authorPool.add(authors.save(new Author(name)));
    }

    Set<String> titles = new LinkedHashSet<>();
    int copyCount = 0;
    int barcode = 1;
    for (int i = 0; i < BOOKS; i++) {
      int s = random.nextInt(SUBJECTS.size());
      Subject subject = SUBJECTS.get(s);

      String base = pick(random, PREFIXES) + " " + pick(random, subject.topics());
      String title = base;
      for (int volume = 2; !titles.add(title); volume++) {
        title = base + " Volume " + volume;
      }

      Book book = new Book();
      book.setTitle(title);
      book.setCategory(savedCategories.get(s));
      book.setIsbn(random.nextInt(10) == 0 ? null : fakeIsbn13(random));
      book.setPublisher(pick(random, PUBLISHERS));
      if (random.nextInt(4) == 0) {
        book.setEdition(List.of("2nd", "3rd", "4th").get(random.nextInt(3)));
      }
      book.setPublishYear((short) (1995 + random.nextInt(31)));
      book.setLanguage(
          subject.category().startsWith("Languages") && random.nextBoolean()
              ? "Amharic"
              : "English");
      book.setShelfLocation(
          subject.shelfPrefix() + "-" + String.format("%02d", 1 + random.nextInt(12)));
      int authorCount = 1 + random.nextInt(3);
      for (int a = 0; a < authorCount; a++) {
        book.getAuthors().add(authorPool.get(random.nextInt(authorPool.size())));
      }
      books.save(book);

      int n = 1 + random.nextInt(3); // 1..3, about 600 in total
      for (int c = 0; c < n; c++) {
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setBarcode(String.format("TVTI-%06d", barcode++));
        copy.setCondition(CopyCondition.values()[random.nextInt(CopyCondition.values().length)]);
        copy.setAcquiredOn(
            LocalDate.of(
                2015 + random.nextInt(11), 1 + random.nextInt(12), 1 + random.nextInt(28)));
        copy.setPriceEtb(BigDecimal.valueOf(300 + random.nextInt(2700)).setScale(2));
        int roll = random.nextInt(100);
        copy.setStatus(
            roll < 2 ? CopyStatus.LOST : roll < 5 ? CopyStatus.DAMAGED : CopyStatus.AVAILABLE);
        copies.save(copy);
        copyCount++;
      }
    }
    log.info(
        "Dev seed: {} categories, {} authors, {} books, {} copies",
        savedCategories.size(),
        authorPool.size(),
        BOOKS,
        copyCount);
  }

  private static <T> T pick(Random random, List<T> list) {
    return list.get(random.nextInt(list.size()));
  }

  /** 978 + 9 random digits + a correct ISBN-13 check digit. */
  private static String fakeIsbn13(Random random) {
    StringBuilder sb = new StringBuilder("978");
    for (int i = 0; i < 9; i++) {
      sb.append(random.nextInt(10));
    }
    int sum = 0;
    for (int i = 0; i < 12; i++) {
      sum += (sb.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
    }
    return sb.append((10 - sum % 10) % 10).toString();
  }
}
