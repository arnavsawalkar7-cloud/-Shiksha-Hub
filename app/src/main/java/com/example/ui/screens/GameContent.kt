package com.example.ui.screens

import com.example.data.model.GameDifficulty
import com.example.data.model.GameType
import com.example.data.repository.ShikshaRepository
import kotlin.random.Random

sealed interface GameChallenge {
    data class MultipleChoice(
        val category: String,
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String
    ) : GameChallenge

    data class MemoryGrid(
        val gridSize: Int,
        val targetCells: Set<Int>,
        val prompt: String,
        val explanation: String
    ) : GameChallenge

    data class WordMatch(
        val prompt: String,
        val pairs: List<Pair<String, String>>,
        val explanation: String
    ) : GameChallenge
}

object GameQuestionBank {

    fun generateSession(
        gameType: GameType,
        difficulty: GameDifficulty,
        isDailyChallenge: Boolean = false
    ): List<GameChallenge> {
        val rng = if (isDailyChallenge) {
            Random(ShikshaRepository.todayDateKey().hashCode() + gameType.ordinal * 31)
        } else {
            Random(System.currentTimeMillis())
        }
        return when (gameType) {
            GameType.MATH -> List(6) { generateMathQuestion(difficulty, rng) }
            GameType.SCIENCE -> scienceQuestions(difficulty, rng).take(6)
            GameType.BRAIN -> generateBrainChallenges(difficulty, rng)
            GameType.ENGLISH -> generateEnglishChallenges(difficulty, rng)
            GameType.GK -> gkQuestions(difficulty, rng).take(6)
        }
    }

    private fun generateMathQuestion(difficulty: GameDifficulty, rng: Random): GameChallenge.MultipleChoice {
        return when (difficulty) {
            GameDifficulty.EASY -> {
                val mode = rng.nextInt(3)
                val a = rng.nextInt(8, 35)
                val b = rng.nextInt(4, 24)
                val (prompt, ans, expl) = when (mode) {
                    0 -> Triple("What is $a + $b?", a + b, "$a + $b equals ${a + b}.")
                    1 -> Triple("What is ${a + b} - $b?", a, "Subtracting $b from ${a + b} leaves $a.")
                    else -> {
                        val x = rng.nextInt(3, 12)
                        val y = rng.nextInt(3, 12)
                        Triple("Calculate $x × $y:", x * y, "$x groups of $y equals ${x * y}.")
                    }
                }
                buildMathOptions(prompt, ans, expl, rng)
            }
            GameDifficulty.MEDIUM -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val pct = listOf(10, 20, 25, 50).random(rng)
                        val base = rng.nextInt(2, 12) * 20
                        val ans = (pct * base) / 100
                        buildMathOptions(
                            "What is $pct% of $base?",
                            ans,
                            "$pct% of $base = ($pct / 100) × $base = $ans.",
                            rng
                        )
                    }
                    1 -> {
                        val x = rng.nextInt(2, 14)
                        val coeff = rng.nextInt(2, 6)
                        val offset = rng.nextInt(3, 15)
                        val rhs = coeff * x + offset
                        buildMathOptions(
                            "Solve for x: ${coeff}x + $offset = $rhs",
                            x,
                            "Subtract $offset from $rhs to get ${rhs - offset}, then divide by $coeff: x = $x.",
                            rng
                        )
                    }
                    else -> {
                        val l = rng.nextInt(5, 18)
                        val w = rng.nextInt(4, 15)
                        val perimeter = 2 * (l + w)
                        buildMathOptions(
                            "Find the perimeter of a rectangle with length $l cm and width $w cm:",
                            perimeter,
                            "Perimeter = 2 × ($l + $w) = $perimeter cm.",
                            rng
                        )
                    }
                }
            }
            GameDifficulty.HARD -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val n = rng.nextInt(11, 21)
                        val add = rng.nextInt(5, 25)
                        val ans = n * n + add
                        buildMathOptions(
                            "Evaluate: ${n}² + $add",
                            ans,
                            "${n}² = ${n * n}, and ${n * n} + $add = $ans.",
                            rng
                        )
                    }
                    1 -> {
                        val speed = rng.nextInt(40, 85)
                        val hours = rng.nextInt(2, 6)
                        val dist = speed * hours
                        buildMathOptions(
                            "A train travels at $speed km/h for $hours hours. How many km does it cover?",
                            dist,
                            "Distance = Speed × Time = $speed × $hours = $dist km.",
                            rng
                        )
                    }
                    else -> {
                        val a = rng.nextInt(12, 35)
                        val b = rng.nextInt(15, 45)
                        val c = rng.nextInt(18, 55)
                        val mean = (a + b + c) / 3
                        val adjustedC = mean * 3 - a - b
                        buildMathOptions(
                            "What is the average (mean) of $a, $b, and $adjustedC?",
                            mean,
                            "Sum = ${a + b + adjustedC}. Divide by 3 to get $mean.",
                            rng
                        )
                    }
                }
            }
        }
    }

    private fun buildMathOptions(
        prompt: String,
        answer: Int,
        explanation: String,
        rng: Random
    ): GameChallenge.MultipleChoice {
        val set = linkedSetOf(answer)
        while (set.size < 4) {
            val delta = listOf(-10, -5, -3, -2, -1, 1, 2, 3, 5, 10).random(rng)
            val candidate = (answer + delta).coerceAtLeast(1)
            set.add(candidate)
        }
        val list = set.shuffled(rng)
        return GameChallenge.MultipleChoice(
            category = "Mathematics",
            prompt = prompt,
            options = list.map { it.toString() },
            correctIndex = list.indexOf(answer),
            explanation = explanation
        )
    }

    private fun scienceQuestions(difficulty: GameDifficulty, rng: Random): List<GameChallenge.MultipleChoice> {
        val easy = listOf(
            GameChallenge.MultipleChoice("Biology", "Which part of a plant absorbs water and minerals from the soil?", listOf("Roots", "Leaves", "Petals", "Stem"), 0, "Roots anchor the plant and absorb water and nutrients from soil."),
            GameChallenge.MultipleChoice("Physics", "What force pulls objects toward the center of the Earth?", listOf("Magnetism", "Gravity", "Friction", "Buoyancy"), 1, "Gravity is the attractive force between masses like Earth and objects on it."),
            GameChallenge.MultipleChoice("Chemistry", "What is the chemical formula for water?", listOf("CO₂", "H₂O", "O₂", "NaCl"), 1, "Each water molecule has 2 Hydrogen atoms and 1 Oxygen atom (H₂O)."),
            GameChallenge.MultipleChoice("Space", "Which planet is known as the Red Planet?", listOf("Venus", "Jupiter", "Mars", "Saturn"), 2, "Mars looks reddish due to iron oxide (rust) on its surface."),
            GameChallenge.MultipleChoice("Biology", "Plants make their own food using sunlight in a process called:", listOf("Respiration", "Digestion", "Photosynthesis", "Evaporation"), 2, "Photosynthesis converts sunlight, water, and CO₂ into glucose and oxygen."),
            GameChallenge.MultipleChoice("Chemistry", "Which state of matter has a definite volume but takes the shape of its container?", listOf("Solid", "Liquid", "Gas", "Plasma"), 1, "Liquids flow to fit their container while keeping constant volume.")
        )
        val medium = listOf(
            GameChallenge.MultipleChoice("Biology", "Which organelle is called the powerhouse of the cell?", listOf("Nucleus", "Ribosome", "Mitochondria", "Golgi body"), 2, "Mitochondria generate ATP energy through cellular respiration."),
            GameChallenge.MultipleChoice("Chemistry", "Which gas makes up about 78% of Earth's atmosphere?", listOf("Oxygen", "Carbon Dioxide", "Nitrogen", "Argon"), 2, "Earth's air is roughly 78% Nitrogen and 21% Oxygen."),
            GameChallenge.MultipleChoice("Physics", "What is the SI unit of electric current?", listOf("Volt", "Ampere", "Ohm", "Watt"), 1, "Electric current is measured in Amperes (A)."),
            GameChallenge.MultipleChoice("Biology", "Which blood cells help fight infections in the human body?", listOf("Red blood cells", "White blood cells", "Platelets", "Plasma"), 1, "White blood cells (leukocytes) defend against pathogens."),
            GameChallenge.MultipleChoice("Physics", "Sound travels fastest through which medium?", listOf("Vacuum", "Air", "Water", "Steel"), 3, "Sound waves travel fastest in solids like steel because particles are tightly packed."),
            GameChallenge.MultipleChoice("Chemistry", "What is the pH of pure neutral water at 25°C?", listOf("0", "5", "7", "14"), 2, "A pH of 7 is neutral; below 7 is acidic and above 7 is basic.")
        )
        val hard = listOf(
            GameChallenge.MultipleChoice("Physics", "According to Newton's Second Law, Force equals:", listOf("Mass ÷ Acceleration", "Mass × Acceleration", "Velocity × Time", "Mass × Velocity"), 1, "Newton's Second Law states F = m × a."),
            GameChallenge.MultipleChoice("Chemistry", "Which subatomic particle determines the atomic number of an element?", listOf("Neutron", "Electron", "Proton", "Photon"), 2, "The number of protons in the nucleus defines the atomic number."),
            GameChallenge.MultipleChoice("Biology", "What molecule carries genetic instructions in most living organisms?", listOf("ATP", "DNA", "Hemoglobin", "Insulin"), 1, "DNA (Deoxyribonucleic Acid) stores hereditary genetic information."),
            GameChallenge.MultipleChoice("Physics", "Approximately how fast does light travel in a vacuum?", listOf("3 × 10⁵ m/s", "3 × 10⁸ m/s", "3 × 10¹⁰ m/s", "3 × 10³ m/s"), 1, "Speed of light c ≈ 3.0 × 10⁸ meters per second."),
            GameChallenge.MultipleChoice("Chemistry", "What type of bond involves sharing electron pairs between atoms?", listOf("Ionic bond", "Covalent bond", "Hydrogen bond", "Metallic bond"), 1, "Covalent bonds form when atoms share pairs of valence electrons."),
            GameChallenge.MultipleChoice("Space", "Which phenomenon bends light from distant galaxies due to massive gravity?", listOf("Doppler shift", "Gravitational lensing", "Solar wind", "Refraction"), 1, "Massive objects curve spacetime, bending light in gravitational lensing.")
        )
        val pool = when (difficulty) {
            GameDifficulty.EASY -> easy
            GameDifficulty.MEDIUM -> medium
            GameDifficulty.HARD -> hard
        }
        return pool.shuffled(rng)
    }

    private fun generateBrainChallenges(difficulty: GameDifficulty, rng: Random): List<GameChallenge> {
        val gridSize = if (difficulty == GameDifficulty.HARD) 4 else 3
        val tileCount = when (difficulty) {
            GameDifficulty.EASY -> 3
            GameDifficulty.MEDIUM -> 4
            GameDifficulty.HARD -> 5
        }
        val memory1 = GameChallenge.MemoryGrid(
            gridSize = gridSize,
            targetCells = (0 until gridSize * gridSize).shuffled(rng).take(tileCount).toSet(),
            prompt = "Memorize the $tileCount glowing tiles, then tap them in order!",
            explanation = "Visual spatial memory strengthens working memory and concentration."
        )
        val memory2 = GameChallenge.MemoryGrid(
            gridSize = gridSize,
            targetCells = (0 until gridSize * gridSize).shuffled(rng).take(tileCount).toSet(),
            prompt = "Round 2 Memory: Remember all $tileCount highlighted squares!",
            explanation = "Chunking grid patterns helps recall complex diagrams faster."
        )

        val patterns = when (difficulty) {
            GameDifficulty.EASY -> listOf(
                GameChallenge.MultipleChoice("Pattern", "Find the next number: 2, 4, 6, 8, ?", listOf("9", "10", "11", "12"), 1, "Each step adds 2."),
                GameChallenge.MultipleChoice("Pattern", "Complete the sequence: 5, 10, 15, 20, ?", listOf("22", "24", "25", "30"), 2, "Skip counting by 5s."),
                GameChallenge.MultipleChoice("Logic", "If all roses are flowers and some flowers fade quickly, which must be true?", listOf("All roses are flowers", "All flowers are roses", "No roses fade", "Roses aren't plants"), 0, "The premise directly states all roses belong to flowers."),
                GameChallenge.MultipleChoice("Pattern", "Find the odd one out: Triangle, Square, Circle, Apple", listOf("Triangle", "Square", "Circle", "Apple"), 3, "Apple is a fruit; the rest are 2D geometric shapes.")
            )
            GameDifficulty.MEDIUM -> listOf(
                GameChallenge.MultipleChoice("Pattern", "Find the next number: 3, 6, 12, 24, ?", listOf("36", "42", "48", "30"), 2, "Each term doubles (×2)."),
                GameChallenge.MultipleChoice("Pattern", "Complete: 1, 4, 9, 16, 25, ?", listOf("30", "35", "36", "49"), 2, "These are perfect squares: 1², 2², 3², 4², 5², 6² = 36."),
                GameChallenge.MultipleChoice("Logic", "Asha is taller than Riya. Riya is taller than Kabir. Who is shortest?", listOf("Asha", "Riya", "Kabir", "Cannot tell"), 2, "Asha > Riya > Kabir, so Kabir is shortest."),
                GameChallenge.MultipleChoice("Pattern", "Letter pattern: A, C, F, J, O, ?", listOf("T", "U", "V", "S"), 1, "Gaps increase by +1 each step: +2, +3, +4, +5, +6 -> U.")
            )
            GameDifficulty.HARD -> listOf(
                GameChallenge.MultipleChoice("Pattern", "Fibonacci sequence: 1, 1, 2, 3, 5, 8, 13, ?", listOf("18", "20", "21", "24"), 2, "Each number is the sum of the two preceding ones (8 + 13 = 21)."),
                GameChallenge.MultipleChoice("Pattern", "Find the next term: 2, 6, 12, 20, 30, ?", listOf("40", "42", "44", "38"), 1, "Differences increase by 2: +4, +6, +8, +10, +12 -> 42."),
                GameChallenge.MultipleChoice("Logic", "If CLOCK is coded as DMPDL, how is BOOK coded?", listOf("CPPL", "CNNL", "DPPL", "BPPL"), 0, "Each letter shifts +1 in the alphabet: B->C, O->P, O->P, K->L."),
                GameChallenge.MultipleChoice("Logic", "A clock shows 3:15. What is the acute angle between hour and minute hands?", listOf("0°", "7.5°", "15°", "22.5°"), 1, "At 3:15, minute hand is at 90° and hour hand moved 7.5° past 90°.")
            )
        }.shuffled(rng)

        return listOf(memory1, patterns[0], patterns[1], memory2, patterns[2], patterns[3])
    }

    private fun generateEnglishChallenges(difficulty: GameDifficulty, rng: Random): List<GameChallenge> {
        val wordMatch = when (difficulty) {
            GameDifficulty.EASY -> GameChallenge.WordMatch(
                prompt = "Match each word to its synonym!",
                pairs = listOf("Happy" to "Joyful", "Fast" to "Quick", "Smart" to "Clever", "Huge" to "Giant"),
                explanation = "Synonyms share similar meanings and enrich your writing."
            )
            GameDifficulty.MEDIUM -> GameChallenge.WordMatch(
                prompt = "Match each word to its synonym!",
                pairs = listOf("Brave" to "Courageous", "Calm" to "Serene", "Ancient" to "Old", "Brief" to "Short"),
                explanation = "Pairing advanced synonyms boosts reading comprehension."
            )
            GameDifficulty.HARD -> GameChallenge.WordMatch(
                prompt = "Match each academic word to its meaning!",
                pairs = listOf("Diligent" to "Hardworking", "Concise" to "Brief", "Resilient" to "Adaptable", "Lucid" to "Clear"),
                explanation = "Strong academic vocabulary improves essays and speeches."
            )
        }

        val mcqs = when (difficulty) {
            GameDifficulty.EASY -> listOf(
                GameChallenge.MultipleChoice("Spelling", "Choose the correctly spelled word:", listOf("Recieve", "Receive", "Receve", "Recive"), 1, "'i' before 'e' except after 'c' -> Receive."),
                GameChallenge.MultipleChoice("Grammar", "Pick the correct verb: 'She ___ to school every day.'", listOf("walk", "walks", "walking", "walked"), 1, "Singular third-person subject 'She' takes 'walks' in simple present."),
                GameChallenge.MultipleChoice("Vocabulary", "What is the antonym (opposite) of 'Generous'?", listOf("Kind", "Selfish", "Helpful", "Polite"), 1, "Selfish is the opposite of generous."),
                GameChallenge.MultipleChoice("Grammar", "Which word is a noun in: 'The bright sun shines warmly'?", listOf("Bright", "Sun", "Shines", "Warmly"), 1, "'Sun' is a thing (noun)."),
                GameChallenge.MultipleChoice("Spelling", "Select the correct spelling:", listOf("Definately", "Definitly", "Definitely", "Definatly"), 2, "Definitely comes from 'finite'.")
            )
            GameDifficulty.MEDIUM -> listOf(
                GameChallenge.MultipleChoice("Grammar", "Choose the correct sentence:", listOf("Neither of the boys are ready.", "Neither of the boys is ready.", "Neither boys is ready.", "Neither of the boy are ready."), 1, "'Neither' is singular and takes 'is'."),
                GameChallenge.MultipleChoice("Vocabulary", "What does 'Benevolent' mean?", listOf("Cruel", "Kind and charitable", "Careless", "Secretive"), 1, "Benevolent means well-meaning and kindly."),
                GameChallenge.MultipleChoice("Spelling", "Choose the correctly spelled word:", listOf("Accomodate", "Acommodate", "Accommodate", "Acomodate"), 2, "Accommodate has double 'c' and double 'm'."),
                GameChallenge.MultipleChoice("Grammar", "Identify the figure of speech: 'Time is a thief.'", listOf("Simile", "Metaphor", "Alliteration", "Onomatopoeia"), 1, "Comparing two unlike things without 'like' or 'as' is a metaphor."),
                GameChallenge.MultipleChoice("Vocabulary", "Pick the antonym of 'Abundant':", listOf("Plentiful", "Scarce", "Rich", "Ample"), 1, "Scarce means insufficient or rare, opposite of abundant.")
            )
            GameDifficulty.HARD -> listOf(
                GameChallenge.MultipleChoice("Vocabulary", "What does 'Ephemeral' mean?", listOf("Lasting forever", "Short-lived", "Extremely loud", "Mysterious"), 1, "Ephemeral describes things that last for a very short time."),
                GameChallenge.MultipleChoice("Grammar", "Select the grammatically accurate sentence:", listOf("Whom did you say called?", "Who did you say called?", "Whomever called left a note.", "Who did you give it to?"), 1, "'Who' is the subject of 'called' ('you did say who called')."),
                GameChallenge.MultipleChoice("Spelling", "Choose the correctly spelled word:", listOf("Conscientious", "Concientious", "Conscienctious", "Consientious"), 0, "Conscientious = con + science + tious."),
                GameChallenge.MultipleChoice("Vocabulary", "A person who speaks multiple languages fluently is a:", listOf("Philatelist", "Polyglot", "Botanist", "Altruist"), 1, "A polyglot knows and uses several languages."),
                GameChallenge.MultipleChoice("Grammar", "Which sentence uses the subjunctive mood correctly?", listOf("If I was rich, I would travel.", "If I were rich, I would travel.", "If I am rich, I would travel.", "If I be rich, I would travel."), 1, "Hypothetical wishes/conditions use 'were'.")
            )
        }.shuffled(rng)

        return listOf(mcqs[0], wordMatch, mcqs[1], mcqs[2], mcqs[3], mcqs[4])
    }

    private fun gkQuestions(difficulty: GameDifficulty, rng: Random): List<GameChallenge.MultipleChoice> {
        val easy = listOf(
            GameChallenge.MultipleChoice("Geography", "Which is the largest ocean on Earth?", listOf("Atlantic Ocean", "Indian Ocean", "Pacific Ocean", "Arctic Ocean"), 2, "The Pacific Ocean covers over 30% of Earth's surface."),
            GameChallenge.MultipleChoice("History", "Who was the first Prime Minister of independent India?", listOf("Mahatma Gandhi", "Jawaharlal Nehru", "Sardar Patel", "Dr. Rajendra Prasad"), 1, "Jawaharlal Nehru served as India's first Prime Minister in 1947."),
            GameChallenge.MultipleChoice("Geography", "Which river is the longest in the world (traditional measure)?", listOf("Amazon", "Nile", "Ganga", "Yangtze"), 1, "The Nile in Africa stretches roughly 6,650 km."),
            GameChallenge.MultipleChoice("Civics", "How many colors are in the Olympic rings (excluding white background)?", listOf("4", "5", "6", "7"), 1, "Blue, yellow, black, green, and red represent the five inhabited continents."),
            GameChallenge.MultipleChoice("Inventions", "Who invented the telephone?", listOf("Thomas Edison", "Alexander Graham Bell", "Nikola Tesla", "Wright Brothers"), 1, "Alexander Graham Bell patented the telephone in 1876."),
            GameChallenge.MultipleChoice("Geography", "Mount Everest lies in which mountain range?", listOf("Andes", "Alps", "Himalayas", "Rockies"), 2, "Mount Everest (8,848.86 m) is in the Himalayas.")
        )
        val medium = listOf(
            GameChallenge.MultipleChoice("History", "In which year did humans first land on the Moon?", listOf("1965", "1969", "1972", "1959"), 1, "Apollo 11 landed on the Moon on July 20, 1969."),
            GameChallenge.MultipleChoice("Geography", "What is the capital city of Australia?", listOf("Sydney", "Melbourne", "Canberra", "Perth"), 2, "Canberra was chosen as Australia's capital in 1908."),
            GameChallenge.MultipleChoice("Science & GK", "Who is known as the 'Missile Man of India'?", listOf("Vikram Sarabhai", "Dr. A.P.J. Abdul Kalam", "C.V. Raman", "Homi Bhabha"), 1, "Dr. A.P.J. Abdul Kalam led India's missile & space programs and served as President."),
            GameChallenge.MultipleChoice("Geography", "Which country is known as the Land of the Rising Sun?", listOf("South Korea", "Japan", "Thailand", "Norway"), 1, "Japan's name (Nihon) literally means 'origin of the sun'."),
            GameChallenge.MultipleChoice("History", "The Magna Carta was signed in 1215 in which country?", listOf("France", "England", "Italy", "Spain"), 1, "King John of England sealed the Magna Carta in 1215."),
            GameChallenge.MultipleChoice("Civics", "Which organization awards the Nobel Prizes?", listOf("United Nations", "Nobel Foundation (Sweden/Norway)", "UNESCO", "Oxford University"), 1, "Alfred Nobel's will established the Nobel Foundation in Stockholm.")
        )
        val hard = listOf(
            GameChallenge.MultipleChoice("History", "Which ancient civilization built Machu Picchu?", listOf("Aztec", "Maya", "Inca", "Olmec"), 2, "Machu Picchu was built by the Inca Empire in the 15th century."),
            GameChallenge.MultipleChoice("Geography", "Which strait separates Asia from North America?", listOf("Strait of Gibraltar", "Bering Strait", "Strait of Malacca", "Bosporus"), 1, "The Bering Strait lies between Russia and Alaska."),
            GameChallenge.MultipleChoice("Civics", "Where is the headquarters of the International Court of Justice?", listOf("Geneva", "New York", "The Hague", "Vienna"), 2, "The ICJ sits at the Peace Palace in The Hague, Netherlands."),
            GameChallenge.MultipleChoice("Inventions", "Who pioneered the World Wide Web in 1989 at CERN?", listOf("Vint Cerf", "Tim Berners-Lee", "Alan Turing", "Ada Lovelace"), 1, "Sir Tim Berners-Lee invented HTTP, HTML, and the World Wide Web."),
            GameChallenge.MultipleChoice("History", "The Harappan / Indus Valley site of Lothal is famous for its:", listOf("Iron pillar", "Ancient dockyard", "Rock-cut temple", "Observatory"), 1, "Lothal in Gujarat had one of the world's earliest known tidal dockyards."),
            GameChallenge.MultipleChoice("Geography", "Which desert is the driest non-polar desert in the world?", listOf("Sahara", "Gobi", "Atacama", "Kalahari"), 2, "The Atacama Desert in Chile is the driest non-polar desert.")
        )
        val pool = when (difficulty) {
            GameDifficulty.EASY -> easy
            GameDifficulty.MEDIUM -> medium
            GameDifficulty.HARD -> hard
        }
        return pool.shuffled(rng)
    }
}
