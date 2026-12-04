package ua.rental.api.servlet;

import ua.rental.api.*;
import ua.rental.model.*;
import ua.rental.repository.*;

import jakarta.servlet.http.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class EquipmentServlet extends HttpServlet {

  private final EquipmentRepository repository;
  private final JsonSupport json;

  private final Map<String, Comparator<EquipmentItem>> comparators;

  public EquipmentServlet(EquipmentRepository repository, JsonSupport json) {
    this.repository = repository;
    this.json = json;

    comparators = Map.of(
        "price", Comparator.comparingDouble(EquipmentItem::getPricePerDay),
        "name", Comparator.comparing(
            EquipmentItem::getName,
            String.CASE_INSENSITIVE_ORDER),
        "identity", Comparator.comparing(EquipmentItem::getInventoryNumber));
  }

  @Override
    protected void service(HttpServletRequest r, HttpServletResponse s)
            throws IOException {

        String path = r.getPathInfo();
        String method = r.getMethod();

        if (path == null || path.isEmpty() || path.equals("/")) {

            if (method.equals("GET")) {
                json.write(s, 200, collection(r));
                return;
            }

            if (method.equals("POST")) {
                EquipmentItem item = json.readValid(r, EquipmentItem.class);
                repository.add(item);

                s.setHeader(
                        "Location",
                        r.getContextPath() + "/api/equipment/"
                                + encode(repository.identityOf(item))
                );

                json.write(s, 201, item);
                return;
            }

            throw new ApiException(405, "Метод не підтримується для колекції");
        }

        if (path.equals("/stats")) {
            if (!method.equals("GET")) {
                throw new ApiException(405, "Метод не підтримується");
            }

            json.write(s, 200, repository.countByCondition());
            return;
        }

        if (path.substring(1).contains("/")) {
            throw new ApiException(404, "Шлях не знайдено");
        }

        String id = decode(path.substring(1));

        switch (method) {

            case "GET" -> {
                EquipmentItem item = repository.findByIdentity(id)
                        .orElseThrow(() ->
                                new ApiException(404, "Обладнання не знайдено"));

                json.write(s, 200, item);
            }

            case "PUT" -> {
                if (repository.findByIdentity(id).isEmpty()) {
                    throw new ApiException(404, "Обладнання не знайдено");
                }

                EquipmentItem item = json.readValid(r, EquipmentItem.class);

                if (!repository.identityOf(item).equals(id)) {
                    throw new ApiException(
                            400,
                            "Identity у тілі не збігається зі шляхом"
                    );
                }

                if (!repository.replace(item)) {
                    throw new ApiException(404, "Обладнання не знайдено");
                }

                json.write(s, 200, item);
            }

            case "DELETE" -> {
                if (!repository.removeByIdentity(id)) {
                    throw new ApiException(404, "Обладнання не знайдено");
                }

                s.setStatus(204);
            }

            default -> throw new ApiException(
                    405,
                    "Метод не підтримується для цього шляху"
            );
        }
    }

private List<EquipmentItem> collection(HttpServletRequest r) {

        String q = r.getParameter("q");
        String min = r.getParameter("minPrice");
        String max = r.getParameter("maxPrice");

        List<EquipmentItem> result = repository.findAll();

        if (q != null && !q.isBlank()) {
          result = repository.searchByName(q);
        }

        if (min != null || max != null) {
          double lo = number(min, 0);
          double hi = number(max, Double.MAX_VALUE);

          if (lo > hi) {
            throw new ApiException(
                400,
                "Мінімальна ціна не може перевищувати максимальну");
          }

          result = repository.searchByPriceRange(lo, hi);

          if (q != null && !q.isBlank()) {
            String normalized = q.toLowerCase(Locale.ROOT);

            result = result.stream()
                .filter(x -> x.getName().toLowerCase(Locale.ROOT)
                    .contains(normalized))
                .toList();
          }
        }

        String sort = r.getParameter("sort");
        String order = r.getParameter("order");

        if (sort != null) {
          Comparator<EquipmentItem> comparator = comparators.get(sort);

          if (comparator == null) {
            throw new ApiException(400, "Невідоме поле sort");
          }

          if (order != null) {
            SortOrder sortOrder;

            try {
              sortOrder = SortOrder.valueOf(order.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
              throw new ApiException(400, "order має бути ASC або DESC");
            }

            if (sortOrder == SortOrder.DESC) {
              comparator = comparator.reversed();
            }
          }

          result = result.stream().sorted(comparator).toList();

        } else if (order != null) {
          try {
            SortOrder.valueOf(order.toUpperCase(Locale.ROOT));
          } catch (IllegalArgumentException ex) {
            throw new ApiException(400, "order має бути ASC або DESC");
          }
        }

        int offset = integer(r.getParameter("offset"), 0);
        int limit = integer(r.getParameter("limit"), Integer.MAX_VALUE);

        return result.stream()
            .skip(offset)
            .limit(limit)
            .toList();
      }

      private double number(String x, double defaultValue) {
        try {
          double n = x == null ? defaultValue : Double.parseDouble(x);

          if (!Double.isFinite(n) || n < 0) {
            throw new NumberFormatException();
          }

          return n;

        } catch (NumberFormatException e) {
          throw new ApiException(
              400,
              "Невалідне числове значення фільтра");
        }
      }

      private int integer(String x, int defaultValue) {
        try {
          int n = x == null ? defaultValue : Integer.parseInt(x);

          if (n < 0) {
            throw new NumberFormatException();
          }

          return n;

        } catch (NumberFormatException e) {
          throw new ApiException(
              400,
              "Параметр limit/offset має бути невід'ємним цілим числом");
        }
      }

      private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
            .replace("+", "%20");
      }

      private String decode(String value) {
        return java.net.URLDecoder.decode(value, StandardCharsets.UTF_8);
      }
    }