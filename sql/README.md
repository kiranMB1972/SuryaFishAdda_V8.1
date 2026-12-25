# sql - the Surya Fish Adda database (MySQL 8.0, schema `suryafishadda`)
| File | What it holds |
|---|---|
| `00_RUN_ALL.sql` | Everything in one run (01 to 04 joined). **Use this one.** |
| `01_tables.sql` | Database and tables, keys |
| `02_indexes.sql` | Indexes (each only when missing) |
| `03_views.sql` | Report views (today's orders, kitchen, delivery, dish sales, daily profit ...) |
| `04_menu_data.sql` | The first 10 dishes in 11 languages |
| `05_daily_work.sql` | Everyday SELECT / UPDATE examples - run one line at a time |

**MySQL Workbench:** File > Open SQL Script > `00_RUN_ALL.sql` > lightning button > right-click SCHEMAS > Refresh All. The last result must show the tables, views and dishes counted.
Every file (00 to 04) can be run again; existing data is never deleted or overwritten. The same files work on Aiven.
If you change a table in Java, change `01_tables.sql` and rebuild `00_RUN_ALL.sql` in the same release (`SqlFolderTest` compares them).
