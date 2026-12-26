package utility.http.html

import classes.Category
import scalatags.Text.all.stringFrag

object Html extends cask.Routes:
    // Imports
    import scala.collection.mutable
    import main.DB.*
    import upickle.default.*
    import utility.parsing.*
    import classes.{LegoPiece, LegoPieceCount, LegoSet}
    import scala.util.Try

    val html: HtmlUtils = new HtmlUtils
    def sendHtmlOutput(content: String, status: Int = 200) =
        cask.Response(content, statusCode = status, headers = Seq("Content-Type" -> "text/html; charset=utf-8"))

    @cask.get("/")
    def index() = sendHtmlOutput(html.RawHTML.overview(db.categories.flatMap(f => f.sets.map(c => (c, f.category)))))

    @cask.staticFiles("/static")
    def staticFiles() = "src/main/scala/utility/static"

    @cask.get("/sets/new")
    def newSet() = sendHtmlOutput(html.RawHTML.setForm(db.categories))

    @cask.postForm("/courses")
    def createSet(setName: String, setNumber: Int, category: String, file: cask.FormFile) =
        val path = os.Path(file.filePath.get)
        val text = os.read(path)
        val catId = db.categoryId(category)
        val set = LegoSet(setNumber, html.escapeHtml(setName), html.pieceCounts(file))
        db.addSet(set, catId.get)
        cask.Redirect(s"/sets/${set.number}")

    @cask.get("/sets/:number")
    def getSet(number: Int) =
        db.sets.find(_.number == number) match
            case Some(set) => sendHtmlOutput(html.setDetailed(set))
            case None      => sendHtmlOutput(html.RawHTML.page("Not found", Seq(scalatags.Text.all.p(s"No LEGO set with number $number"))), 404)
    @cask.get("/categories")
    def categories() = sendHtmlOutput(html.categoriesDetailed)

    initialize()
