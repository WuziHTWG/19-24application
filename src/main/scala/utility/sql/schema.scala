package utility.sql

object Schema:
    val ddl = Seq(
        """CREATE TABLE IF NOT EXISTS categoryrow (
          |id INTEGER PRIMARY KEY,
          |category TEXT NOT NULL UNIQUE
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS legosetrow (
          |id INTEGER PRIMARY KEY,
          |number INTEGER NOT NULL UNIQUE,
          |name TEXT NOT NULL,
          |categoryid INTEGER NOT NULL,
          |FOREIGN KEY (categoryid) REFERENCES categoryrow(id)
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS legopicerow (
          |partnumber INTEGER PRIMARY KEY,
          |price REAL NOT NULL,
          |color TEXT NOT NULL
          |)""".stripMargin,
        """CREATE TABLE IF NOT EXISTS legopiececountrow (
          |setid INTEGER NOT NULL,
          |piecepartnumber INTEGER NOT NULL,
          |count INTEGER NOT NULL,
          |PRIMARY KEY (setid, piecepartnumber),
          |FOREIGN KEY (setid) REFERENCES legosetrow(id),
          |FOREIGN KEY (piecepartnumber) REFERENCES legopicerow(partnumber)
          |)""".stripMargin
    )
