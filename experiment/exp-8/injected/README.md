# Exp-8 error-injected tables

Each archive contains the complete noisy CSV tables for one dataset. The corresponding clean tables are in [datasets.zip](../../datasets.zip). Use the clean table to discover DCs and the noisy tables to measure violation recall.

| Directory | Datasets | Seeds | Tables |
|---|---|---|---:|
| mixed | All ten datasets | 261221, 261222, 261223 | 30 |
| copies | flights, food, ncvoter, tax500k | 9301, 9302, 9303 | 12 |

**Mixed noise.** We select 0.1% of rows for edits. Each attribute has an independent 0.5 probability of being selected for a change. Text edits use character insertion, deletion, substitution or transposition. Numeric edits use a perturbation or another value from the same column. Independently, we sample 0.1% of original rows and append their unmodified copies.

**Conflicting copies.** We append copies of 3% of rows. For each copy we replace three consecutive attributes with values from another row and resample if no value changes. The original rows remain in the table.

## Extraction and verification

From this directory, extract one archive with 7-Zip or 7zz. For example, run the following command.

```sh
7z x flights.7z
```

Each `<dataset>/<mode>/<seed>/` directory contains two files.

- `dirty.csv` contains the entire table, including its header.
- `dirty.ids` lists affected row indices, one per line, starting at zero after the header. It includes rows that actually changed and all appended rows. These indices identify affected tuples, not violating pairs.

[manifest.csv](manifest.csv) lists the row counts and SHA-256 digests for both files in each run. Verify the unmodified bytes immediately after extraction. For example, compare the following outputs with the corresponding row for flights.

```sh
sha256sum flights/mixed/261221/dirty.csv flights/mixed/261221/dirty.ids
```
