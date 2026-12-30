# ShopSphere catalogue performance

How fast are the public catalogue endpoints, and what did each optimisation change?
This file holds the "before" photo, the "after" photos, and the method that makes them comparable.

**Status**

- [X] Baseline (before) recorded
- [X] Query plans (before) recorded
- [X] Id tiebreaker fix committed, and request 3 plus plans 4.4 and 4.4b re-taken (sections 3.1 and 4.5)
- [X] Rare search term baseline recorded (request 5, section 3.2)
- [ ] Indexes added (migration names noted in section 7)
- [ ] After indexes measured (section 8, stage 1)
- [ ] Redis caching added (rule noted in section 7)
- [ ] After indexes plus Redis measured (section 8, stage 2)
- [ ] Claim written in section 8.4

> Rule: no improvement percentage appears anywhere in this file until the "after" results exist.

---

## 1. Environment (fill in once, keep identical for every later session)

| Item | Value |
|---|---|
| Date of baseline | 2026-12-20 |
| Machine and OS | MacBook Air M4 (macOS) |
| Java version | 21 |
| Spring Boot version | 4.1.3 |
| PostgreSQL | 16.16 in Docker, host port 5433 |
| How the app was started | normal Run, not Debug |
| Products in table (total) | 100001 |
| Products active | 100001 |
| Products matching "mouse" | 12500 |
| Rare search term used for request 5 | keyboard #488 |
| Products matching the rare term | 15 |
| Categories | 10 |
| SQL logging (`show-sql`) | false |
| Authentication on requests | none: public endpoints, no token |
| Laptop plugged in, heavy apps closed | yes |

---

## 2. Method

**Warm-up.** Before timing, each URL is called 10 times and the results are discarded. The first calls include JVM warm-up and cold caches.

**Timing.** Each request is called 50 times per run, and there are 3 separate runs per request, with about a minute between runs. The metric is the total request time reported by curl, converted to milliseconds.

**Statistics per run.** Average, median, minimum and maximum. The median ignores one-off slow requests, so it is the headline figure.

**Headline per request.** The median of the three run medians.

**Noise level.** The difference between the highest and lowest run medians for a request, as a percentage of the lowest. Any later improvement smaller than the noise level is not reported as an improvement.

### Requests measured

| # | Request                  | URL                                                                        |
|---|--------------------------|----------------------------------------------------------------------------|
| 1 | Default list             | `GET /api/products`                                                        |
| 2 | Text search, common word | `GET /api/products?q=mouse`                                                |
| 3 | Filtered and sorted      | `GET /api/products?categoryId=1&minPrice=100&maxPrice=2000&sort=price,asc` |
| 4 | One product by id        | `GET /api/products/100009`                                                 |
| 5 | Text search, rare word   | `GET /api/products?q=keyboard%20%23488` (term in section 1)                |

Request 3 changed when the id tiebreaker was added to every sort: its query now sorts by price and then id. The first measurement (section 3, "pre-fix") used price only, so request 3 is measured again in section 3.1, and that re-take is its true baseline.

### Exact command used

The exact timing loop that was run, so every later session repeats it character for character:

```
for i in {1..50}; do curl -s -o /dev/null -w "%{time_total}\n" "URL"; done | sort -n | awk '{ a[NR]=$1; print "Run " NR ": " $1 "s"; s+=$1 } END { print "\nAverage: " sprintf("%.4f", s/NR) "s\nMedian:  " sprintf("%.4f", (a[25]+a[26])/2) "s" }'
```

Note: the loop sorts the times before printing them, so the "Run N" labels are positions in sorted order (fastest first), not the order the requests were made. The median is computed correctly from the sorted values.

### Checklist before every measurement session

Tick one column per session.

| Check | Baseline | After indexes | After Redis |
|---|---|---|---|
| `show-sql` is false and the app was restarted | yes | | |
| App started with a normal Run (not Debug) | yes | | |
| Docker database container running, nothing else heavy on it | yes | | |
| No token on any request | yes | | |
| Row counts unchanged since the baseline | yes | | |
| `ANALYZE` run on `products` (after any index change) | n/a | | |
| 10 warm-up calls per URL done and discarded | yes | | |
| Laptop plugged in, other heavy apps closed | yes | | |

---

## 3. Baseline results (before)

All times in milliseconds. Requests 1, 2 and 4 are final. Request 3 below is "pre-fix"; see section 3.1.

| Request                                               | Run | Average | Median  | Min      | Max      |
|-------------------------------------------------------|-----|---------|---------|----------|----------|
| 1 Default list                                        | 1   | 24.5 ms | 23.5 ms | 22.91 ms | 51.11 ms |
| 1 Default list                                        | 2   | 23.9 ms | 23.1 ms | 22.25 ms | 48.79 ms |
| 1 Default list                                        | 3   | 23.6 ms | 22.8 ms | 22.34 ms | 45.58 ms |
| 2 Text search                                         | 1   | 51.2 ms | 50.3 ms | 49.18 ms | 85.30 ms |
| 2 Text search                                         | 2   | 50.0 ms | 49.2 ms | 48.11 ms | 81.87 ms |
| 2 Text search                                         | 3   | 49.9 ms | 49.2 ms | 48.17 ms | 80.93 ms |
| 3 Filtered and sorted (pre-fix, sorted by price only) | 1   | 21.5 ms | 20.6 ms | 17.82 ms | 46.18 ms |
| 3 Filtered and sorted (pre-fix, sorted by price only) | 2   | 19.2 ms | 18.1 ms | 17.55 ms | 43.26 ms |
| 3 Filtered and sorted (pre-fix, sorted by price only) | 3   | 18.8 ms | 17.5 ms | 16.67 ms | 42.33 ms |
| 4 One product by id                                   | 1   | 3.9 ms  | 3.8 ms  | 3.02 ms  | 8.36 ms  |
| 4 One product by id                                   | 2   | 2.9 ms  | 2.8 ms  | 2.01 ms  | 4.43 ms  |
| 4 One product by id                                   | 3   | 3.0 ms  | 3.0 ms  | 2.21 ms  | 4.19 ms  |

### 3.1 Request 3 re-taken after the id tiebreaker fix

Take this after the fix is committed and before any index exists. Use these rows as the baseline for request 3.

| Request | Run | Average | Median | Min | Max |
|---|---|---|---|---|---|
| 3 Filtered and sorted (after tiebreaker fix) | 1 |21.2 ms |20.1 ms |18.73 ms |50.04 ms |
| 3 Filtered and sorted (after tiebreaker fix) | 2 |20.0 ms |18.8 ms |17.87 ms |51.72 ms |
| 3 Filtered and sorted (after tiebreaker fix) | 3 |19.1 ms |18.3 ms |17.19 ms |42.16 ms |

### 3.2 Request 5, rare search term

Take this before any index exists.

| Request | Run | Average | Median | Min | Max |
|---|---|---|---|---|---|
| 5 Text search, rare word | 1 |25.1 ms |24.3 ms |23.22 ms |52.78 ms |
| 5 Text search, rare word | 2 |23.9 ms |23.5 ms |22.57 ms |38.65 ms |
| 5 Text search, rare word | 3 |24.1 ms |23.4 ms |22.48 ms |45.58 ms |

### Baseline summary

| Request | Headline: median of run medians (ms) | Noise level (%) |
|---|---|---|
| 1 Default list |23.1 ms |3.1% |
| 2 Text search (common word) |49.2 ms |2.2% |
| 3 Filtered and sorted (pre-fix, for reference only) |18.1 ms |17.7% |
| 3 Filtered and sorted (after tiebreaker fix, the real baseline) |18.8 ms |9.8 % |
| 4 One product by id |3.0 ms |35.7% |
| 5 Text search (rare word) |23.5 ms |3.8 % |

**Fixed overhead.** Request 4 is almost pure overhead (HTTP, Spring, JSON). No database change can push any other request below this number: 3.0 ms.

---

## 4. Query plans (before)

All queries below were run with `EXPLAIN (ANALYZE, BUFFERS)` in TablePlus, with real values in place of the `?` placeholders. Use exactly the same options for every after plan, so the execution times are comparable.

### 4.1 Default list

- Execution time (ms): 33.4ms
- Main nodes seen (for example Seq Scan, Sort, Limit): Parallel Seq Scan on products, Hash Join with categories, Sort (top-N heapsort), Gather Merge, Limit
- Rows removed by filter: 0. PostgreSQL omits that line when nothing is removed.
- Buffers (shared hit / read): shared hit 2316, read 0. Everything came from memory, nothing from disk.

```
Limit  (cost=5549.03..5551.33 rows=20 width=378) (actual time=31.922..33.261 rows=20 loops=1)
  Buffers: shared hit=2316
  ->  Gather Merge  (cost=5549.03..12313.79 rows=58824 width=378) (actual time=31.920..33.258 rows=20 loops=1)
        Workers Planned: 1
        Workers Launched: 1
        Buffers: shared hit=2316
        ->  Sort  (cost=4549.02..4696.08 rows=58824 width=378) (actual time=27.634..27.636 rows=20 loops=2)
              Sort Key: p1_0.created_at DESC, p1_0.id DESC
              Sort Method: top-N heapsort  Memory: 35kB
              Buffers: shared hit=2316
              Worker 0:  Sort Method: top-N heapsort  Memory: 35kB
              ->  Hash Join  (cost=16.98..2983.74 rows=58824 width=378) (actual time=0.165..14.556 rows=50000 loops=2)
                    Hash Cond: (p1_0.category_id = c1_0.id)
                    Buffers: shared hit=2272
                    ->  Parallel Seq Scan on products p1_0  (cost=0.00..2810.24 rows=58824 width=144) (actual time=0.025..7.856 rows=50000 loops=2)
                          Filter: active
                          Buffers: shared hit=2222
                    ->  Hash  (cost=13.10..13.10 rows=310 width=234) (actual time=0.054..0.055 rows=10 loops=2)
                          Buckets: 1024  Batches: 1  Memory Usage: 9kB
                          Buffers: shared hit=2
                          ->  Seq Scan on categories c1_0  (cost=0.00..13.10 rows=310 width=234) (actual time=0.024..0.026 rows=10 loops=2)
                                Buffers: shared hit=2
Planning:
  Buffers: shared hit=7
Planning Time: 0.807 ms
Execution Time: 33.383 ms
```

My reading, in my own words: To return the 20 newest products, PostgreSQL reads the whole products table, about 100,000 rows, across two parallel processes. It joins every row to the 10 categories and only then sorts to keep the top 20. The sort is cheap because it keeps only 20 rows. The cost is reading and joining everything first. All 2,316 buffers came from memory with no disk reads, so this is CPU work on the full table, not slow disk. An index in the same order as the ORDER BY should let it read about 20 rows.

### 4.1b Default list count

- Execution time: 21.1 ms
- Main nodes: Aggregate over Seq Scan
- Rows counted: 100,001; rows removed by filter: 0
- Buffers: shared hit 2,222, read 0

```
Aggregate  (cost=3472.00..3472.01 rows=1 width=8) (actual time=20.914..20.915 rows=1 loops=1)
  Buffers: shared hit=2222
  ->  Seq Scan on products p1_0  (cost=0.00..3222.00 rows=100000 width=8) (actual time=0.093..15.670 rows=100001 loops=1)
        Filter: active
        Buffers: shared hit=2222
Planning Time: 0.592 ms
Execution Time: 21.063 ms
```

My reading, in my own words: The count scans all 100,001 active products to produce one number. It reads the entire table and costs about as much as the page query. It runs on every request where the first page is full. The result is the same until a product changes, so it is a good candidate to cache or to stop computing exactly. An index can shrink the scan but cannot make counting everything instant.

### 4.2 Text search (q=mouse)

- Execution time (ms): 42.9ms
- Estimated rows vs actual rows on the scan: 160 vs 12,500
- Rows removed by filter: 87,501
- Buffers (shared hit / read): shared hit 2,232, read 0
- Main nodes: Seq Scan, Nested Loop with Memoize and Index Scan on categories_pkey, Sort (top-N), Limit

```
Limit  (cost=3735.30..3735.35 rows=20 width=378) (actual time=42.768..42.770 rows=20 loops=1)
  Buffers: shared hit=2232
  ->  Sort  (cost=3735.30..3735.70 rows=160 width=378) (actual time=42.767..42.768 rows=20 loops=1)
        Sort Key: p1_0.created_at DESC, p1_0.id DESC
        Sort Method: top-N heapsort  Memory: 35kB
        Buffers: shared hit=2232
        ->  Nested Loop  (cost=0.16..3731.05 rows=160 width=378) (actual time=0.145..39.360 rows=12500 loops=1)
              Buffers: shared hit=2232
              ->  Seq Scan on products p1_0  (cost=0.00..3722.00 rows=160 width=144) (actual time=0.094..36.013 rows=12500 loops=1)
"                    Filter: (active AND (lower((name)::text) ~~ '%mouse%'::text))"
                    Rows Removed by Filter: 87501
                    Buffers: shared hit=2222
              ->  Memoize  (cost=0.16..0.47 rows=1 width=234) (actual time=0.000..0.000 rows=1 loops=12500)
                    Cache Key: p1_0.category_id
                    Cache Mode: logical
                    Hits: 12495  Misses: 5  Evictions: 0  Overflows: 0  Memory Usage: 1kB
                    Buffers: shared hit=10
                    ->  Index Scan using categories_pkey on categories c1_0  (cost=0.15..0.46 rows=1 width=234) (actual time=0.007..0.007 rows=1 loops=5)
                          Index Cond: (id = p1_0.category_id)
                          Buffers: shared hit=10
Planning Time: 0.588 ms
Execution Time: 42.857 ms
```

My reading, in my own words: A name containing text can't use a normal index, so PostgreSQL scans all 100,001 rows, keeps the 12,500 that match "mouse", joins them to categories and sorts them to get the newest 20. The scan is about 36 of the 43 ms. The categories lookup is not a problem, because it was cached after 5 misses. The planner guessed 160 matches against 12,500 actual, because it can't estimate %text% patterns well. The filter is `lower(name) LIKE '%mouse%'`, which PostgreSQL prints with its LIKE operator `~~`. A trigram index on `lower(name)` can serve that operator.

### 4.3 Count query for the search

- Execution time (ms): 39.1ms
- Main nodes seen: Aggregate over Seq Scan
- Buffers (shared hit / read): shared hit 2,222, read 0

```
Aggregate  (cost=3722.40..3722.41 rows=1 width=8) (actual time=39.025..39.026 rows=1 loops=1)
  Buffers: shared hit=2222
  ->  Seq Scan on products p1_0  (cost=0.00..3722.00 rows=160 width=8) (actual time=0.107..38.461 rows=12500 loops=1)
"        Filter: (active AND (lower((name)::text) ~~ '%mouse%'::text))"
        Rows Removed by Filter: 87501
        Buffers: shared hit=2222
Planning Time: 0.360 ms
Execution Time: 39.106 ms
```

My reading, in my own words: The count repeats the same full scan with the same filter and counts the 12,500 matches. It costs nearly as much as the page query, so one search request scans the table twice.

### 4.4 Filtered and sorted page (pre-fix: sorted by price only)

Taken before the id tiebreaker fix. Re-take it in section 4.5.

- Execution time: 20.6 ms
- Estimated vs actual rows: 1,838 vs 1,896
- Rows removed by filter: 98,105
- Buffers: shared hit 2,226, read 0
- Main nodes: Nested Loop, Seq Scan on categories (1 row), Seq Scan on products, Sort (top-N), Limit

```
Limit  (cost=4053.16..4053.21 rows=20 width=378) (actual time=20.574..20.577 rows=20 loops=1)
  Buffers: shared hit=2226
  ->  Sort  (cost=4053.16..4057.76 rows=1838 width=378) (actual time=20.570..20.572 rows=20 loops=1)
        Sort Key: p1_0.price
        Sort Method: top-N heapsort  Memory: 33kB
        Buffers: shared hit=2226
        ->  Nested Loop  (cost=0.00..4004.26 rows=1838 width=378) (actual time=0.025..19.882 rows=1896 loops=1)
              Buffers: shared hit=2223
              ->  Seq Scan on categories c1_0  (cost=0.00..13.88 rows=1 width=234) (actual time=0.011..0.017 rows=1 loops=1)
                    Filter: (id = 1)
                    Rows Removed by Filter: 9
                    Buffers: shared hit=1
              ->  Seq Scan on products p1_0  (cost=0.00..3972.00 rows=1838 width=144) (actual time=0.012..19.598 rows=1896 loops=1)
"                    Filter: (active AND (price >= '100'::numeric) AND (price <= '2000'::numeric) AND (category_id = 1))"
                    Rows Removed by Filter: 98105
                    Buffers: shared hit=2222
Planning:
  Buffers: shared hit=19
Planning Time: 0.707 ms
Execution Time: 20.642 ms
```

My reading, in my own words: Only 1,896 of 100,001 products match category 1 with a price between 100 and 2000. With no index on category_id or price, PostgreSQL reads every row and throws away 98,105 of them. It then sorts the 1,896 by price to return 20. The estimate was almost exact, so statistics are fine. What's missing is an index. The sort key is price alone, so products with equal prices can come back in a different order between requests, which is why the id tiebreaker was added.

### 4.4b Filtered count

- Execution time: 21.2 ms
- Main nodes: Aggregate over Seq Scan
- Rows counted: 1,896; removed by filter: 98,105
- Buffers: shared hit 2,222, read 0

```
Aggregate  (cost=3976.59..3976.61 rows=1 width=8) (actual time=21.122..21.122 rows=1 loops=1)
  Buffers: shared hit=2222
  ->  Seq Scan on products p1_0  (cost=0.00..3972.00 rows=1838 width=8) (actual time=0.107..20.982 rows=1896 loops=1)
"        Filter: (active AND (price >= '100'::numeric) AND (price <= '2000'::numeric) AND (category_id = 1))"
        Rows Removed by Filter: 98105
        Buffers: shared hit=2222
Planning Time: 0.534 ms
Execution Time: 21.222 ms
```

My reading, in my own words: The count does the same full scan as the page query to count the same 1,896 rows, so this request also scans the table twice. One category-and-price index could serve both queries.

### 4.5 Re-taken after the id tiebreaker fix

The count query does not change with the sort, so 4.4b stays valid. Re-take only the page query (4.4).

#### 4.5a Filtered and sorted page (sorted by price, then id)

- Execution time: 18.1 ms
- Main nodes: Nested Loop, Seq Scan on categories (1 row), Seq Scan on products, Sort (top-N heapsort), Limit
- Rows removed by filter: 98,105
- Buffers: shared hit 2,226, read 0

```
Limit  (cost=4053.16..4053.21 rows=20 width=378) (actual time=18.019..18.022 rows=20 loops=1)
  Buffers: shared hit=2226
  ->  Sort  (cost=4053.16..4057.76 rows=1838 width=378) (actual time=18.016..18.017 rows=20 loops=1)
        Sort Key: p1_0.price, p1_0.id
        Sort Method: top-N heapsort  Memory: 33kB
        Buffers: shared hit=2226
        ->  Nested Loop  (cost=0.00..4004.26 rows=1838 width=378) (actual time=0.034..17.421 rows=1896 loops=1)
              Buffers: shared hit=2223
              ->  Seq Scan on categories c1_0  (cost=0.00..13.88 rows=1 width=234) (actual time=0.020..0.021 rows=1 loops=1)
                    Filter: (id = 1)
                    Rows Removed by Filter: 9
                    Buffers: shared hit=1
              ->  Seq Scan on products p1_0  (cost=0.00..3972.00 rows=1838 width=144) (actual time=0.013..17.147 rows=1896 loops=1)
"                    Filter: (active AND (price >= '100'::numeric) AND (price <= '2000'::numeric) AND (category_id = 1))"
                    Rows Removed by Filter: 98105
                    Buffers: shared hit=2222
Planning:
  Buffers: shared hit=67
Planning Time: 0.794 ms
Execution Time: 18.074 ms
```

My reading, in my own words: The plan has the same shape as before the tiebreaker. PostgreSQL still scans every product, throws away 98,105, and sorts the 1,896 matches. The only change is the sort key, which now reads price, id, and that costs nothing noticeable. The estimate was 1,838 against 1,896 actual, so the statistics are fine. What's missing is still an index on category and price.

### 4.6 Rare search term (before indexes)

#### 4.6a Page query

- Execution time: 36.6 ms
- Main nodes: Seq Scan on products, Hash Join with categories, Sort (quicksort), Limit
- Rows removed by filter: 99,986
- Buffers: shared hit 2,226, read 0
```
Limit  (cost=3739.17..3739.19 rows=10 width=378) (actual time=36.502..36.505 rows=15 loops=1)
  Buffers: shared hit=2226
  ->  Sort  (cost=3739.17..3739.19 rows=10 width=378) (actual time=36.500..36.502 rows=15 loops=1)
        Sort Key: p1_0.created_at DESC, p1_0.id DESC
        Sort Method: quicksort  Memory: 28kB
        Buffers: shared hit=2226
        ->  Hash Join  (cost=16.98..3739.00 rows=10 width=378) (actual time=3.354..36.434 rows=15 loops=1)
              Hash Cond: (p1_0.category_id = c1_0.id)
              Buffers: shared hit=2223
              ->  Seq Scan on products p1_0  (cost=0.00..3722.00 rows=10 width=144) (actual time=3.293..36.365 rows=15 loops=1)
"                    Filter: (active AND (lower((name)::text) ~~ '%keyboard #488%'::text))"
                    Rows Removed by Filter: 99986
                    Buffers: shared hit=2222
              ->  Hash  (cost=13.10..13.10 rows=310 width=234) (actual time=0.031..0.032 rows=10 loops=1)
                    Buckets: 1024  Batches: 1  Memory Usage: 9kB
                    Buffers: shared hit=1
                    ->  Seq Scan on categories c1_0  (cost=0.00..13.10 rows=310 width=234) (actual time=0.009..0.011 rows=10 loops=1)
                          Buffers: shared hit=1
Planning:
  Buffers: shared hit=14
Planning Time: 0.550 ms
Execution Time: 36.567 ms
```

My reading, in my own words: Only 15 products match the term, but PostgreSQL still reads all 100,001 rows and tests the lowercased name on each one. It removes 99,986 and keeps 15. The scan is about 36 of the 36.6 ms. The join and sort are now trivial, because they handle 15 rows instead of the 12,500 that "mouse" produced. The planner guessed 10 matches against 15 actual, which is much closer than its guess for the common word. This is where a trigram index should help most.

#### 4.6b Count query

- Execution time: 37.7 ms
- Main nodes: Aggregate over Seq Scan
- Buffers: shared hit 2,222, read 0

Recorded for completeness; the app does not run this query for this term

```
Aggregate  (cost=3722.03..3722.04 rows=1 width=8) (actual time=37.693..37.693 rows=1 loops=1)
  Buffers: shared hit=2222
  ->  Seq Scan on products p1_0  (cost=0.00..3722.00 rows=10 width=8) (actual time=3.512..37.680 rows=15 loops=1)
"        Filter: (active AND (lower((name)::text) ~~ '%keyboard #488%'::text))"
        Rows Removed by Filter: 99986
        Buffers: shared hit=2222
Planning Time: 0.245 ms
Execution Time: 37.741 ms
```

My reading, in my own words: The count repeats the same full scan with the same filter and counts the 15 matches. As a query it costs about the same as the page query.

---

## 5. Findings (before)

1. Slowest request and by how much: Request 2 (text search), median 49.2 ms.
   It is 25.7 ms slower than the next slowest (default list, 23.1 ms) and
   46.2 ms above the fixed overhead.
2. Fixed overhead (from request 4): 3.0 ms
3. Noise level: default list 3.1 %, text search 2.2 %, filtered and sorted 17.7 %,
   one product by id 35.7 % (about 1 ms), request 3 re-taken 9.8%, rare word search 3.8%. Improvements below these are not reported.
4. Wasted work per plan: every query reads the whole products table
   (2,222 buffers, about 100,001 rows) and returns very little of it.
    - Default list: reads and joins all rows, returns 20.
    - Text search: discards 87,501 rows, keeps 12,500, returns 20.
    - Filtered and sorted: discards 98,105 rows, keeps 1,896, returns 20.
    - All three counts: the same full scan to produce one number.
    - rare word: the scan discards 99,986 rows and keeps 15. 
5. A paged request runs two queries (the page and the count). Combined database
   time for the search: 82.0 ms (42.9 page + 39.1 count, measured with
   EXPLAIN ANALYZE, so it includes timing overhead and is not comparable to curl).
   To compare database time between before and after, always use the same
   EXPLAIN options, and never compare it with an HTTP time.
6. The pre-fix filtered query sorted by price only, so rows with equal prices had
   no stable order. The id tiebreaker was added to every sort, and request 3 and plan 4.4
   were re-taken (sections 3.1 and 4.5).
7. See "The count is skipped" below

---

### Hypotheses to test

Each fix is a guess until the after run proves it.

| Endpoint            | Hypothesis                                                                                   | Planned fix                                                      | How I will verify                                                        |
|---------------------|----------------------------------------------------------------------------------------------|------------------------------------------------------------------|--------------------------------------------------------------------------|
| Default list        | The cost is reading and joining all ~100,000 rows before the limit; the sort itself is cheap | Partial index on newest-first order for active products          | Repeat the runs, then `EXPLAIN` shows an Index Scan and no Sort node     |
| Text search         | The leading-wildcard match forces a full scan                                                | Trigram index on the lowercased name                             | Repeat the runs, then `EXPLAIN` shows an index scan                      |
| Filtered and sorted | Already narrow, so likely small gain                                                         | Composite index: category_id, then price, then id (active only)  | Compare against the noise level, and `EXPLAIN` shows no Sort node        |
| One product by id   | Mostly fixed overhead                                                                        | Redis, expecting little change                                   | Compare against the noise level                                          |
| Count queries       | The exact total costs a second scan                                                          | Cache the count, or a lighter paging type                        | Measure the count on its own                                             |

### Housekeeping indexes (not part of the catalogue claim)

PostgreSQL does not index foreign keys automatically.

| Column | Used by | Planned |
|---|---|---|
| `products.seller_id` | The seller's own product list | Plain index |
| `products.category_id` | The "category still has products" check on delete (includes inactive products) | Plain index |

---

## 6. Rules for later sessions

Every later session must repeat sections 1 to 4 with **identical** settings, the same requests, the same commands, the same row counts and the same machine setup. Anything that differs is written down in section 7. The code that builds each query (including the sort) must be the same as in the matching baseline.

---

## 7. What changed between before and after

| Change | Name or description | Date |
|---|---|---|
| Id tiebreaker on every sort | Code change in `ProductService`, with tests |2026-12-29 |
| Migration 1 | idx_products_name_trgm |2026-12-30 |
| Migration 2 | idx_products_active_newest |2026-12-30 |
| Migration 3 | idx_products_active_category_price |2026-12-30 |
| Migration 4 | idx_products_category |2026-12-30 |
| Migration 5 | idx_products_seller_newest |2026-12-30 |
| Redis cache | TBD (see the cache table below) | |
| Anything else | TBD | |

### Cache design (planned values, update if they change)

| Cache | Key | Expiry | Cleared when |
|---|---|---|---|
| One active product | the product id | about 10 minutes | that product changes, or its category is renamed |
| Public list and search pages | text (trimmed, lowercase), category, min price, max price, page, size, sort | about 60 seconds | any product write, or a category rename |
| Category list | fixed key | about 1 hour | any category write |

Never cached: carts, orders, payments, anything behind a token, stock read during checkout.

---

## 8. After results and the claim

### 8.0 After plans

Run all the queries with the same `EXPLAIN (ANALYZE, BUFFERS)` options and the same values. Run `VACUUM (ANALYZE) products` first.

#### Stage 1: after indexes

| Query                                     | Execution time before (ms) | Execution time after (ms) | Index used                                                        | Seq Scan still present?                           |
|-------------------------------------------|----------------------------|---------------------------|-------------------------------------------------------------------|---------------------------------------------------|
| 4.1 Default list                          | 33.4                       | 0.70                      | idx_products_active_newest (Index Scan)                           | NO                                                |
| 4.1b Default list count                   | 21.1                       | 18.20                     | idx_products_active_newest (Index Only Scan)                      | NO                                                |
| 4.2 Text search page (common word)        | 42.9                       | 0.47                      | idx_products_active_newest (Index Scan with name filter)          | NO                                                |
| 4.3 Text search count (common word)       | 39.1                       | 18.86                     | idx_products_name_trgm (Bitmap Index Scan, then Bitmap Heap Scan) | NO                                                |
| 4.5a Filtered page (after tiebreaker fix) | 18.1                       | 0.55                      | idx_products_active_category_price (Index Scan)                   | NO                                                |
| 4.4b Filtered count                       | 21.2                       | 1.28                      | idx_products_active_category_price (Index Only Scan)              | NO                                                |
| 4.6a Rare word page                       | 36.6                       | 1.68                      | idx_products_name_trgm (Bitmap Index Scan)                        | No on products (only the 10-row categories table) |
| 4.6b Rare word count                      | 37.7                       | 1.74                      | idx_products_name_trgm (Bitmap Index Scan)                        | NO                                                |


4.1 Default list
```
Limit  (cost=0.57..2.71 rows=20 width=378) (actual time=0.397..0.450 rows=20 loops=1)
  Buffers: shared hit=25
  ->  Nested Loop  (cost=0.57..10689.52 rows=100001 width=378) (actual time=0.395..0.446 rows=20 loops=1)
        Buffers: shared hit=25
        ->  Index Scan using idx_products_active_newest on products p1_0  (cost=0.42..8192.49 rows=100001 width=144) (actual time=0.293..0.305 rows=20 loops=1)
              Buffers: shared hit=5
        ->  Memoize  (cost=0.16..0.18 rows=1 width=234) (actual time=0.006..0.006 rows=1 loops=20)
              Cache Key: p1_0.category_id
              Cache Mode: logical
              Hits: 10  Misses: 10  Evictions: 0  Overflows: 0  Memory Usage: 2kB
              Buffers: shared hit=20
              ->  Index Scan using categories_pkey on categories c1_0  (cost=0.15..0.17 rows=1 width=234) (actual time=0.009..0.009 rows=1 loops=10)
                    Index Cond: (id = p1_0.category_id)
                    Buffers: shared hit=20
Planning Time: 1.125 ms
Execution Time: 0.709 ms
```

4.1b Default list count
```
Aggregate  (cost=3302.44..3302.45 rows=1 width=8) (actual time=18.076..18.077 rows=1 loops=1)
  Buffers: shared hit=387
  ->  Index Only Scan using idx_products_active_newest on products p1_0  (cost=0.42..3052.43 rows=100001 width=8) (actual time=0.229..11.500 rows=100001 loops=1)
        Heap Fetches: 0
        Buffers: shared hit=387
Planning Time: 0.591 ms
Execution Time: 18.206 ms
```

4.2 Text search page (common word)
```
Limit  (cost=0.57..15.42 rows=20 width=378) (actual time=0.206..0.352 rows=20 loops=1)
  Buffers: shared hit=18
  ->  Nested Loop  (cost=0.57..8996.80 rows=12121 width=378) (actual time=0.205..0.348 rows=20 loops=1)
        Buffers: shared hit=18
        ->  Index Scan using idx_products_active_newest on products p1_0  (cost=0.42..8692.50 rows=12121 width=144) (actual time=0.143..0.263 rows=20 loops=1)
"              Filter: (lower((name)::text) ~~ '%mouse%'::text)"
              Rows Removed by Filter: 134
              Buffers: shared hit=8
        ->  Memoize  (cost=0.16..0.18 rows=1 width=234) (actual time=0.003..0.003 rows=1 loops=20)
              Cache Key: p1_0.category_id
              Cache Mode: logical
              Hits: 15  Misses: 5  Evictions: 0  Overflows: 0  Memory Usage: 1kB
              Buffers: shared hit=10
              ->  Index Scan using categories_pkey on categories c1_0  (cost=0.15..0.17 rows=1 width=234) (actual time=0.008..0.008 rows=1 loops=5)
                    Index Cond: (id = p1_0.category_id)
                    Buffers: shared hit=10
Planning:
  Buffers: shared hit=1
Planning Time: 0.928 ms
Execution Time: 0.477 ms
```

4.3 Text search count (common word)
```
Aggregate  (cost=2544.43..2544.44 rows=1 width=8) (actual time=18.779..18.780 rows=1 loops=1)
  Buffers: shared hit=2240
  ->  Bitmap Heap Scan on products p1_0  (cost=110.31..2514.12 rows=12121 width=8) (actual time=2.847..17.953 rows=12500 loops=1)
"        Recheck Cond: (lower((name)::text) ~~ '%mouse%'::text)"
        Filter: active
        Heap Blocks: exact=2222
        Buffers: shared hit=2240
        ->  Bitmap Index Scan on idx_products_name_trgm  (cost=0.00..107.28 rows=12121 width=0) (actual time=2.471..2.471 rows=12500 loops=1)
"              Index Cond: (lower((name)::text) ~~ '%mouse%'::text)"
              Buffers: shared hit=18
Planning:
  Buffers: shared hit=1
Planning Time: 0.428 ms
Execution Time: 18.863 ms
```

4.5a Filtered page (after tiebreaker fix)
```
Limit  (cost=0.56..57.68 rows=20 width=378) (actual time=0.201..0.499 rows=20 loops=1)
  Buffers: shared hit=25
  ->  Nested Loop  (cost=0.56..5375.02 rows=1882 width=378) (actual time=0.200..0.492 rows=20 loops=1)
        Buffers: shared hit=25
        ->  Index Scan using idx_products_active_category_price on products p1_0  (cost=0.42..5343.32 rows=1882 width=144) (actual time=0.166..0.419 rows=20 loops=1)
"              Index Cond: ((category_id = 1) AND (price >= '100'::numeric) AND (price <= '2000'::numeric))"
              Buffers: shared hit=23
        ->  Materialize  (cost=0.15..8.17 rows=1 width=234) (actual time=0.002..0.002 rows=1 loops=20)
              Buffers: shared hit=2
              ->  Index Scan using categories_pkey on categories c1_0  (cost=0.15..8.17 rows=1 width=234) (actual time=0.023..0.025 rows=1 loops=1)
                    Index Cond: (id = 1)
                    Buffers: shared hit=2
Planning Time: 0.588 ms
Execution Time: 0.556 ms
```

4.4b Filtered count
```
Aggregate  (cost=87.47..87.48 rows=1 width=8) (actual time=1.252..1.253 rows=1 loops=1)
  Buffers: shared hit=13
  ->  Index Only Scan using idx_products_active_category_price on products p1_0  (cost=0.42..82.76 rows=1882 width=8) (actual time=0.144..0.982 rows=1896 loops=1)
"        Index Cond: ((category_id = 1) AND (price >= '100'::numeric) AND (price <= '2000'::numeric))"
        Heap Fetches: 0
        Buffers: shared hit=13
Planning Time: 0.382 ms
Execution Time: 1.287 ms
```

4.6a Rare word page
```
Limit  (cost=158.68..158.71 rows=10 width=378) (actual time=1.532..1.539 rows=15 loops=1)
  Buffers: shared hit=58
  ->  Sort  (cost=158.68..158.71 rows=10 width=378) (actual time=1.531..1.535 rows=15 loops=1)
        Sort Key: p1_0.created_at DESC, p1_0.id DESC
        Sort Method: quicksort  Memory: 28kB
        Buffers: shared hit=58
        ->  Hash Join  (cost=120.35..158.52 rows=10 width=378) (actual time=1.366..1.430 rows=15 loops=1)
              Hash Cond: (p1_0.category_id = c1_0.id)
              Buffers: shared hit=58
              ->  Bitmap Heap Scan on products p1_0  (cost=103.38..141.51 rows=10 width=144) (actual time=1.269..1.326 rows=15 loops=1)
"                    Recheck Cond: (lower((name)::text) ~~ '%keyboard #488%'::text)"
                    Filter: active
                    Heap Blocks: exact=4
                    Buffers: shared hit=57
                    ->  Bitmap Index Scan on idx_products_name_trgm  (cost=0.00..103.38 rows=10 width=0) (actual time=1.228..1.229 rows=15 loops=1)
"                          Index Cond: (lower((name)::text) ~~ '%keyboard #488%'::text)"
                          Buffers: shared hit=53
              ->  Hash  (cost=13.10..13.10 rows=310 width=234) (actual time=0.056..0.057 rows=10 loops=1)
                    Buckets: 1024  Batches: 1  Memory Usage: 9kB
                    Buffers: shared hit=1
                    ->  Seq Scan on categories c1_0  (cost=0.00..13.10 rows=310 width=234) (actual time=0.037..0.040 rows=10 loops=1)
                          Buffers: shared hit=1
Planning:
  Buffers: shared hit=1
Planning Time: 1.520 ms
Execution Time: 1.681 ms
```

4.6b Rare word count
```
Aggregate  (cost=141.54..141.55 rows=1 width=8) (actual time=1.549..1.550 rows=1 loops=1)
  Buffers: shared hit=57
  ->  Bitmap Heap Scan on products p1_0  (cost=103.38..141.51 rows=10 width=8) (actual time=1.432..1.494 rows=15 loops=1)
"        Recheck Cond: (lower((name)::text) ~~ '%keyboard #488%'::text)"
        Filter: active
        Heap Blocks: exact=4
        Buffers: shared hit=57
        ->  Bitmap Index Scan on idx_products_name_trgm  (cost=0.00..103.38 rows=10 width=0) (actual time=1.390..1.391 rows=15 loops=1)
"              Index Cond: (lower((name)::text) ~~ '%keyboard #488%'::text)"
              Buffers: shared hit=53
Planning:
  Buffers: shared hit=1
Planning Time: 1.139 ms
Execution Time: 1.742 ms
```

### 8.1 After summary (HTTP, headline medians)

| Request | Before median (ms) | After indexes (ms) | Change (%) | After indexes + Redis, repeated calls (ms) | Change (%) | Larger than the noise level? |
|---|---|---|---|---|---|---|
| 1 Default list | 23.1 |7.6 |67.10% | | | |
| 2 Text search (common word) | 49.2 |9.1 |81.50% | | | |
| 3 Filtered and sorted | 18.8 (re-taken) |5.1 |72.87% | | | |
| 4 One product by id | 3.0 |3.1 |-3.33% | | | |
| 5 Text search (rare word) | 23.5 |4.6 |80.42% | | | |

Change (%) = (before − after) ÷ before × 100.

Report a request only if its change is larger than its noise level. If a change is smaller, write "no reliable change".

### 8.2 Search term tests

| Search term | Matches | Before median (ms) | After indexes (ms) | After Redis, repeated (ms) | Plan after indexes (index used) |
|---|---|---|---|---|---|
| Common word ("mouse") | 12,500 | 49.2 |9.1 | |Index Scan with name filter , Bitmap Index Scan , Bitmap Heap Scan |
| Rare word | 15 | 23.5 |4.6 | |Bitmap Index Scan |

### 8.3 Redis stage: hit and miss separately

The measurement loops call the same URL 50 times, so nearly every call is a cache hit. Record the three cases separately and say the hit rate.

| Request | First call, cold (ms) | Repeated calls, hit path, median (ms) | Varied mix, median (ms) | Hit rate in the varied mix (%) |
|---|---|---|---|---|
| 1 Default list | | | | |
| 2 Text search | | | | |
| 3 Filtered and sorted | | | | |
| 4 One product by id | | | | |

Varied mix: rotate through about 30 different search terms and category and price combinations, so some calls miss.

### 8.4 The claim I can defend

On a catalogue of TBD products, the median latency of TBD fell from TBD ms to TBD ms (TBD %) after TBD, measured over TBD runs of TBD requests each, on TBD. State the stage, and whether the figure is the cache-hit path.

---

## 9. Limitations (keep honest)

- One machine, one client, no concurrent users.
- Synthetic seed data with repetitive names.
- HTTP-level times include fixed overhead, so they improve less than database-level times.
- `EXPLAIN ANALYZE` times include timing overhead and are only comparable with other `EXPLAIN ANALYZE` times made with the same options.
- Repeated identical requests give a near-perfect cache hit rate, which flatters Redis. The varied-mix numbers are closer to real traffic.
- Results from other hardware or data sizes will differ.

---

## 10. Raw data

The terminal output of each run (the loop's printed times, average and median) is recorded in section 3. To keep the raw values as well, save each run's printed output in `docs/perf-data/`, one file per run, named like `before-search-run1.txt` and `after-indexes-search-run1.txt`.