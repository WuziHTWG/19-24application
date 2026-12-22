package utility.http.html
import classes.*
import scala.util.Try
import scala.collection.mutable
import main.DB.*
import upickle.default.*
import utility.Exception.*
import utility.Utility.round

private[html] final class HtmlUtils:

    val sets = mutable.LinkedHashMap.from(
        db.categories.flatMap(category => category.sets.map(set => set.number -> (set, category.category)))
    )

    object RawHTML:
        def page(title: String, body: String): String =
            s"""<!doctype html>
            |<html lang="en">
            |<head><meta charset="utf-8">
            |<meta name="viewport" content="width=device-width, initial-scale=1"><title>$title</title>
            |<link rel="stylesheet" href="/static/style.css"></head>
            |<body>
            |<header><h1>Lego-Inventar</h1>
            | <nav><a href="/">Sets</a> | <a href="/sets/new">New Set</a> | <a href="/categories"> Categories </a></nav>
            |</header>
            |<main>$body</main>
            |<footer></footer>
            |</body>
            |</html>""".stripMargin
        def test(msg: String): String =
            page(msg, msg)
        def setForm(categories: List[Category]): String =
            val options = categories.map(p => s"""<option value="${p.category}">${p.category}</option>""").mkString
            page(
                "New course",
                s"""<h2>New course</h2>
                |<form method="post" action="/courses" enctype="multipart/form-data">
                |    <label for="category">Category</label>
                |    <select id="category" name="category">$options</select>
                |    <label for="setName">Set-Name</label>
                |    <input id="setName" name="setName" type="text"required>
                |    <label for="setNumber">Set-Number</label>
                |    <input id="setNumber" name="setNumber" type="number" required>
                |    <label for="file">Set file (JSON or CSV)</label>
                |    <input id="file" name="file" type="file" accept=".json,.csv" required>
                |    <button type="submit">Save</button>
                |    </form>
                    """.stripMargin
            )
        def setRow(set: LegoSet, category: String, isLargest: Boolean): String =
            val totalPieces = set.pieces.map(_.count).sum
            val highlightClass = if isLargest then " class=\"most-pieces\"" else ""

            s"""<tr$highlightClass>
            |<td><a href="/sets/${set.number}">${set.number}</a></td>
            |<td><a href="/sets/${set.number}">${set.name}</a></td>
            |<td><a href="/sets/${set.number}">$category</a></td>
            |<td><a href="/sets/${set.number}">$totalPieces</a></td>
            |</tr>""".stripMargin
        def overview(rows: List[(LegoSet, String)]): String =
            val maxPieces = rows
                .map { case (set, _) =>
                    set.pieces.map(_.count).sum
                }
                .maxOption
                .getOrElse(0)

            val tableRows = rows
                .map { case (set, category) =>
                    val totalPieces = set.pieces.map(_.count).sum
                    setRow(set, category, totalPieces == maxPieces)
                }
                .mkString("\n")

            page(
                "Categories",
                s"""<h2>Categories</h2>
                |<table class="main-table">
                | <thead><tr><th>Set Number</th><th>Set Name</th><th>Category</th><th>Pieces</th></tr></thead>
                | <tbody>$tableRows</tbody>
                |</table>""".stripMargin
            )

    object Svg:
        def sizeSvg(sets: List[LegoSet], h: Int = 200, barW: Int = 70, gap: Int = 20): String =
            val w = sets.size * (barW + gap) + gap
            val most = sets.map(_.pieces.size).maxOption.getOrElse(1).max(1)
            val perPiece = h.toDouble / most
            val bars = sets.zipWithIndex
                .map { (c, i) =>
                    val height = math.max(1, c.pieces.size * perPiece)
                    s"""<rect x="${gap + i * (barW + gap)}" y="${h - height}" width="$barW" height="$height" fill="navy"/>"""
                }
                .mkString("\n ")
            s"""<svg viewBox="0 0 $w $h" width="$w" height="$h">
            | $bars
            |</svg>""".stripMargin

    def setDetailed(set: LegoSet): String =
        def pieceRow(piece: LegoPieceCount): String =
            s"<tr><td>${piece.count}</td><td>${piece.piece.partNumber}</td><td>${piece.piece.price.get}</td><td>${round(piece.piece.price.get * piece.count)}</td></tr>"
        def pieceTable(rows: String): String =
            s"""<table><thead><tr><th>Count</th><th>Partnumber</th><th>Price per Piece</th><th>Total Price</th></tr></thead>
               |<tbody>$rows</tbody></table>""".stripMargin

        val pieces = set.pieces.map(pieceRow).mkString("\n")
        val total = round(set.pieces.map(f => f.count * f.piece.price.get).sum)
        val totalPieceCount = set.pieces.map(_.count).sum
        val canSplitTable = set.pieces.size >= 3
        val splitTables =
            if canSplitTable then
                (0 until 3)
                    .map { index =>
                        val start = set.pieces.size * index / 3
                        val end = set.pieces.size * (index + 1) / 3
                        s"""<div class="piece-table-column">${pieceTable(
                                set.pieces.slice(start, end).map(pieceRow).mkString("\n")
                            )}</div>"""
                    }
                    .mkString("\n")
            else ""
        RawHTML.page(
            s"Detailed View: $set.name",
            s"""<article class="set-detail">
                |<h2>Detailed View: ${set.name}</h2>
                |<div class="set-detail-grid">
                |<section class="detail-stat"><h3>Set number</h3><p>${set.number}</p></section>
                |<section class="detail-stat"><h3>Piece types</h3><p>${set.pieces.size}</p></section>
                |<section class="detail-stat"><h3>Total pieces</h3><p>$totalPieceCount</p></section>
                |<section class="set-pieces${if canSplitTable then " split-on-wide" else ""}"><h3>Pieces</h3>
                |<div class="piece-table-standard">${pieceTable(
                  s"$pieces<tr></tr><tr><td></td><td></td><td><strong>Total:</strong></td><td>${total}</td></tr>"
              )}</div>
                |${
                  if canSplitTable then s"""<div class="piece-table-columns">$splitTables</div>
                    |<p class="piece-total"><strong>Total:</strong> $total</p>""".stripMargin
                  else ""
              }
                |</section>
                |</div>
                |</article>""".stripMargin
        )
        /*RawHTML.page(
            s"Detailed View: $set.name",
            s"""<article>
                |<h2>Detailed View: ${set.name}</h2>
                |<section><h3>Pieces</h3>
                |<table><thead><tr><th>Count</th><th>Partnumber</th><th>Price per Piece</th><th>Total Price</th></tr></thead>
                |<tbody>$pieces
                |<tr></tr>
                |<tr><td></td><td></td><td><strong>Total:</strong></td><td>${total}</td></tr>
                |</tbody></table></section>
                |
                |<section><h3>Students per course</h3>${Svg.sizeSvg(allSets)}</section>
                |</article>""".stripMargin
        )
         */
    private def categoryRow(cat: Category): String =
        s"<tr><td>${cat.category}</td><td>${cat.sets.flatMap(s => s.pieces.map(p => p.count)).sum}</td></tr>"

    def categoriesDetailed: String =
        RawHTML.page(
            "Categories",
            s"""<h2>Categories</h2>
            |<table>
            | <thead><tr><th>Category</th><th>Total Piece Count</th></tr></thead>
            | <tbody>${db.categories.map(f => categoryRow(f)).mkString("\n")}</tbody>
            |</table>""".stripMargin
        )
    def escapeHtml(s: String): String =
        s.flatMap {
            case '&'  => "&amp;"
            case '<'  => "&lt;"
            case '>'  => "&gt;"
            case '"'  => "&quot;"
            case '\'' => "&#39;"
            case c    => c.toString
        }

    private def readPieceCounts(file: cask.FormFile): List[LegoPieceCount] =
        tryTo {
            val path = os.Path(file.filePath.get)

            if file.fileName.toLowerCase.endsWith(".json") then
                upickle.default.read[List[LegoPieceCount]](os.read(path))
            else if file.fileName.toLowerCase.endsWith(".csv") then
                val lines = os.read.lines(path)
                require(
                    lines.headOption.exists(_.trim == "partNumber,price,color,count"),
                    "Erwarteter CSV-Header: partNumber,price,color,count"
                )

                lines
                    .drop(1)
                    .filter(_.trim.nonEmpty)
                    .map { line =>
                        val fields = line.split(",", -1).map(_.trim)
                        require(fields.length == 4, s"Ungültige CSV-Zeile: $line")

                        val partNumber = fields(0).toInt
                        val price = Option.when(fields(1).nonEmpty)(fields(1).toDouble)
                        val color = fields(2)
                        val count = fields(3).toInt

                        require(color.nonEmpty, "Farbe darf nicht leer sein")
                        require(count > 0, "Count muss größer als 0 sein")

                        LegoPieceCount(LegoPiece(partNumber, price, color), count)
                    }
                    .toList
            else throw new IllegalArgumentException("Nur JSON- und CSV-Dateien werden unterstützt")
        }.get
    private def ensurePiecesExist(
        pieceCounts: List[LegoPieceCount]
    ): List[LegoPieceCount] =
        pieceCounts.map { pieceCount =>
            val partNumber = pieceCount.piece.partNumber

            db.pieces.find(_.partNumber == partNumber) match
                case Some(existingPiece) =>
                    pieceCount.copy(piece = existingPiece)

                case None =>
                    db.addPiece(pieceCount.piece)
                    pieceCount
        }
    def pieceCounts(file: cask.FormFile): List[LegoPieceCount] =
        ensurePiecesExist(readPieceCounts(file))
