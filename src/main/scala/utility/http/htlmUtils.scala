package utility.http.html

import classes.*
import scala.collection.mutable
import main.DB.*
import upickle.default.*
import utility.Exception.*
import utility.Utility.round
import scalatags.Text.all.*
import scalatags.Text.Frag

private[html] final class HtmlUtils:

    val sets = mutable.LinkedHashMap.from(
        db.categories.flatMap(category => category.sets.map(set => set.number -> (set, category.category)))
    )

    object RawHTML:
        def page(title: String, body: Seq[Frag]): String =
            "<!doctype html>" + html(lang := "en")(
                head(
                    meta(attr("charset") := "utf-8"),
                    meta(name := "viewport", attr("content") := "width=device-width, initial-scale=1"),
                    tag("title")(title),
                    link(rel := "stylesheet", href := "/static/style.css")
                ),
                scalatags.Text.all.body(
                    header(
                        h1("Lego-Inventar"),
                        tag("nav")(
                            a(href := "/")("Sets"),
                            " | ",
                            a(href := "/sets/new")("New Set"),
                            " | ",
                            a(href := "/categories")("Categories")
                        )
                    ),
                    tag("main")(body),
                    footer()
                )
            ).render

        def setForm(categories: List[Category]): String =
            def categorySelect(categories: List[Category]): Frag =
                select(id := "category", name := "category")(
                    categories.map(c => option(value := c.category)(c.category))
                )
            page(
                "New course",
                Seq(
                    h2("New course"),
                    form(method := "post", action := "/courses", enctype := "multipart/form-data")(
                        label(attr("for") := "category")("Category"),
                        categorySelect(categories),
                        label(attr("for") := "setName")("Set-Name"),
                        input(id := "setName", name := "setName", `type` := "text", required),
                        label(attr("for") := "setNumber")("Set-Number"),
                        input(id := "setNumber", name := "setNumber", `type` := "number", required),
                        label(attr("for") := "file")("Set file (JSON or CSV)"),
                        input(id := "file", name := "file", `type` := "file", accept := ".json,.csv", required),
                        button(`type` := "submit")("Save")
                    )
                )
            )

        def setRow(set: LegoSet, category: String, isLargest: Boolean): Frag =
            val totalPieces = set.pieces.map(_.count).sum
            val rowClass = if isLargest then cls := "most-pieces" else cls := ""
            val url = s"/sets/${set.number}"
            val partsPrice =
                if set.pieces.forall(_.piece.price.isDefined) then
                    val total = set.pieces.map(p => p.count * p.piece.price.get).sum
                    f"$total%.2f €"
                else "-"

            tr(rowClass)(
                td(a(href := url)(set.number)),
                td(a(href := url)(raw(set.name))),
                td(a(href := url)(categoryBadge(category))),
                td(a(href := url)(totalPieces)),
                td(a(href := url)(partsPrice))
            )

        def overview(rows: List[(LegoSet, String)]): String =
            val maxPieces = rows.map { case (set, _) => set.pieces.map(_.count).sum }.maxOption.getOrElse(0)
            val tableRows = rows.map { case (set, category) =>
                setRow(set, category, set.pieces.map(_.count).sum == maxPieces)
            }
            page(
                "Categories",
                Seq(
                    h2("Categories"),
                    table(cls := "main-table")(
                        thead(
                            tr(
                                th("Set Number"),
                                th("Set Name"),
                                th("Category"),
                                th("Pieces"),
                                th("Parts Price")
                            )
                        ),
                        tbody(tableRows)
                    )
                )
            )

    object Svg:
        def sizeSvg(sets: List[LegoSet], h: Int = 200, barW: Int = 70, gap: Int = 20): String =
            val w = sets.size * (barW + gap) + gap
            val most = sets.map(_.pieces.size).maxOption.getOrElse(1).max(1)
            val perPiece = h.toDouble / most
            val bars = sets.zipWithIndex.map { (set, i) =>
                val height = math.max(1, set.pieces.size * perPiece)
                tag("rect")(
                    attr("x") := (gap + i * (barW + gap)).toString,
                    attr("y") := (h - height).toString,
                    attr("width") := barW.toString,
                    attr("height") := height.toString,
                    attr("fill") := "navy"
                )
            }
            tag("svg")(
                attr("viewBox") := s"0 0 $w $h",
                attr("width") := w.toString,
                attr("height") := h.toString
            )(bars).render

    def setDetailed(set: LegoSet): String =
        def pieceRow(piece: LegoPieceCount): Frag =
            tr(
                td(piece.count),
                td(piece.piece.partNumber),
                td(piece.piece.price.get),
                td(round(piece.piece.price.get * piece.count))
            )

        def pieceTable(rows: Seq[Frag]): Frag =
            table(
                thead(tr(th("Count"), th("Partnumber"), th("Price per Piece"), th("Total Price"))),
                tbody(rows)
            )
        def pieceTypeRatio(set: LegoSet): Frag =
            val total = set.pieces.map(_.count).sum

            val types = set.pieces
                .map(_.piece.partNumber)
                .distinct
                .size

            val percentage =
                if total > 0 then types * 100.0 / total
                else 0.0

            div(cls := "piece-type-ratio")(
                p(s"$types / $total types"),
                tag("progress")(
                    attr("value") := types.toString,
                    attr("max") := total.max(1).toString
                ),
                p(f"$percentage%.1f %%")
            )
        val total = round(set.pieces.map(p => p.count * p.piece.price.get).sum)
        val totalPieceCount = set.pieces.map(_.count).sum
        val typeCount = set.pieces.size
        val averagePerType = round(if typeCount > 0 then totalPieceCount.toDouble / typeCount else 0.0)
        val canSplitTable = set.pieces.size >= 3
        val standardRows = set.pieces.map(pieceRow) ++ Seq(
            tr(),
            tr(td(), td(), td(strong("Total:")), td(total))
        )
        val splitTables = if canSplitTable then
            (0 until 3).map { index =>
                val start = set.pieces.size * index / 3
                val end = set.pieces.size * (index + 1) / 3
                div(cls := "piece-table-column")(pieceTable(set.pieces.slice(start, end).map(pieceRow)))
            }
        else Seq.empty

        val wideTables = if canSplitTable then
            Seq(
                div(cls := "piece-table-columns")(splitTables),
                p(cls := "piece-total")(strong("Total:"), " ", total, " €")
            )
        else Seq.empty

        RawHTML.page(
            s"Detailed View: ${set.name}",
            Seq(
                tag("article")(cls := "set-detail")(
                    h2("Detailed View: ", raw(set.name)),
                    div(cls := "set-detail-grid")(
                        tag("section")(cls := "detail-stat")(h3("Set number"), p(set.number)),
                        tag("section")(cls := "detail-stat")(h3("Piece types"), p(typeCount)),
                        tag("section")(cls := "detail-stat")(h3("Total pieces"), p(totalPieceCount)),
                        tag("section")(cls := "detail-stat")(
                            h3("Piece type ratio"),
                            pieceTypeRatio(set)
                        ),
                        tag("section")(cls := "detail-stat centered-stat")(
                            h3("Average qty. / type"),
                            p(averagePerType, " Pieces per Type")
                        ),
                        tag("section")(cls := "detail-stat centered-stat")(h3("Total parts price"), p(total, " €")),
                        tag("section")(cls := (if canSplitTable then "set-pieces split-on-wide"
                                               else "set-pieces"))(
                            h3("Pieces"),
                            div(cls := "piece-table-standard")(pieceTable(standardRows)),
                            wideTables
                        )
                    )
                )
            )
        )

    private def categoryBadge(category: String): Frag =
        val colorClass = category match
            case "City"    => "badge-city"
            case "Technic" => "badge-technic"
            case _         => "badge-default"

        span(cls := s"category-badge $colorClass")(category)

    private def categoryRow(cat: Category): Frag =
        tr(td(cat.category), td(cat.sets.flatMap(s => s.pieces.map(_.count)).sum))

    private def bar(value: Int, max: Int): Frag =
        val percent = if max > 0 then value * 100.0 / max else 0.0
        div(cls := "bar-track")(
            div(cls := "bar-fill", style := s"width: $percent%")()
        )

    def categoriesDetailed: String =
        def totalPieces(cat: Category): Int =
            cat.sets.flatMap(_.pieces.map(_.count)).sum

        val maxPieces = db.categories.map(totalPieces).maxOption.getOrElse(0)

        RawHTML.page(
            "Categories",
            Seq(
                h2("Categories"),
                table(cls := "main-table")(
                    thead(
                        tr(
                            th("Category"),
                            th("Total Unique Pieces"),
                            th("Comparison")
                        )
                    ),
                    tbody(
                        db.categories.map { cat =>
                            val total = totalPieces(cat)

                            tr(
                                td(cat.category),
                                td(total),
                                td(bar(total, maxPieces))
                            )
                        }
                    )
                )
            )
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
