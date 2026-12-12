package utility.sql

object Schema:
    val ddl = Seq(
        """CREATE TABLE IF NOT EXISTS category_row (
          |id INTEGER PRIMARY KEY,
          |category TEXT NOT NULL UNIQUE
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS lego_set_row (
          |id INTEGER PRIMARY KEY,
          |number INTEGER NOT NULL UNIQUE,
          |name TEXT NOT NULL,
          |category_id INTEGER NOT NULL,
          |FOREIGN KEY (category_id) REFERENCES category_row(id)
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS lego_piece_row (
          |part_number INTEGER PRIMARY KEY,
          |price REAL,
          |color TEXT NOT NULL
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS lego_piece_count_row (
          |set_id INTEGER NOT NULL,
          |piece_part_number INTEGER NOT NULL,
          |count INTEGER NOT NULL,
          |PRIMARY KEY (set_id, piece_part_number),
          |FOREIGN KEY (set_id) REFERENCES lego_set_row(id),
          |FOREIGN KEY (piece_part_number) REFERENCES lego_piece_row(part_number)
          |)""".stripMargin
    )
