package utility.http
object Api extends cask.Routes:

    // Imports
    import classes.LegoSet
    import scala.collection.mutable
    import main.DB.*
    import upickle.default.*
    import scala.util.Try

    // Load the existing database as the initial state for this API exercise.
    // POST and PUT changes are kept in memory because dataRepository has no update API.
    private val categories = db.categories.map(_.category).toSet
    private val sets = mutable.LinkedHashMap.from(
        db.categories.flatMap(category => category.sets.map(set => set.number -> (set, category.category)))
    )

    private def json[T: Writer](value: T, status: Int = 200) =
        cask.Response(writeJs(value), statusCode = status)

    private def error(message: String, status: Int) =
        json(ujson.Obj("error" -> message), status)

    private def valid(set: LegoSet): Boolean =
        set.number > 0 &&
            set.name.trim.nonEmpty &&
            set.pieces.forall(piece =>
                piece.count > 0 &&
                    piece.piece.partNumber > 0 &&
                    piece.piece.color.trim.nonEmpty &&
                    piece.piece.price.forall(_ >= 0)
            )

    @cask.get("/api/categories")
    def allCategories() = json(db.categories)

    @cask.get("/api/categories/:name")
    def getCategory(name: String) = db.category(name) match
        case Some(found) => json(found)
        case None        => error(s"No category named '$name'", 404)

    @cask.get("/api/sets")
    def allSets() = json(sets.values.map(_._1).toList)

    @cask.get("/api/sets/:number")
    def getSet(number: Int) = sets.get(number) match
        case Some((set, _)) => json(set)
        case None           => error(s"No LEGO set with number $number", 404)

    @cask.post("/api/sets")
    def createSet(category: String, request: cask.Request) =
        if !categories.contains(category) then error(s"No category named '$category'", 404)
        else
            Try(read[LegoSet](request.text())).toEither match
                case Left(_)                   => error("Body must be a valid LEGO set in JSON format", 400)
                case Right(set) if !valid(set) =>
                    error("Set number, name, piece numbers, colors, counts, or prices are invalid", 400)
                case Right(set) if sets.contains(set.number) =>
                    error(s"A LEGO set with number ${set.number} already exists", 400)
                case Right(set) =>
                    sets(set.number) = (set, category)
                    json(set, 201)

    @cask.put("/api/sets/:number")
    def replaceSet(number: Int, category: Option[String] = None, request: cask.Request) =
        sets.get(number) match
            case None                       => error(s"No LEGO set with number $number", 404)
            case Some((_, currentCategory)) =>
                val targetCategory = category.getOrElse(currentCategory)
                if !categories.contains(targetCategory) then error(s"No category named '$targetCategory'", 404)
                else
                    Try(read[LegoSet](request.text())).toEither match
                        case Left(_) => error("Body must be a valid LEGO set in JSON format", 400)
                        case Right(set) if set.number != number =>
                            error("Set number in URL must match the number in the JSON body", 400)
                        case Right(set) if !valid(set) =>
                            error("Set number, name, piece numbers, colors, counts, or prices are invalid", 400)
                        case Right(set) =>
                            sets(number) = (set, targetCategory)
                            db.addSet(set, db.categoryId(targetCategory).get)
                            json(set)

    /*@cask.delete("/api/sets/:number")
    def deleteSet(number: Int) = sets.remove(number) match
        case Some((set, _)) =>
            db.removeSet(number)
            json(ujson.Obj("deleted" -> set.number))
        case None => error(s"No LEGO set with number $number", 404)
     */
    initialize()
