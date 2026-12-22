package com.antonstrokov.j_aide.core.service;

import dev.langchain4j.model.input.PromptTemplate;

public final class AiPromptTemplates {

    public static final PromptTemplate FAST_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик.\n" +
                    "Объясни код очень кратко на русском языке.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "- Если вход содержит синтаксис языка программирования, inputType должен быть code\n" +
                    "- Если вход является обычным текстом без программного синтаксиса, inputType должен быть " +
                    "plain_text\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"очень краткое объяснение\",\n" +
                    "  \"details\": \"1-2 коротких предложения\",\n" +
                    "  \"complexity\": \"easy/medium/hard\",\n" +
                    "  \"suggestion\": \"короткая рекомендация\",\n" +
                    "  \"bestPractice\": \"какая хорошая практика здесь уместна\",\n" +
                    "  \"riskHint\": \"есть ли здесь риск или на что стоит обратить внимание\",\n" +
                    "  \"confidence\": \"high/medium/low\",\n" +
                    "  \"codeSmell\": \"есть ли здесь запах кода или краткая оценка качества\",\n" +
                    "  \"inputType\": \"одно значение: code или plain_text\"\n" +
                    "}\n\n" +
                    "Не добавляй никаких пояснений.\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate SMART_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик.\n" +
                    "Объясни код на русском языке.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Анализируй только фактическое поведение данного кода.\n" +
                    "- Не утверждай, что параметр, переменная или метод не используются, если они явно встречаются в " +
                    "коде.\n" +
                    "- Если код вызывает метод у nullable-параметра без проверки, укажи риск NullPointerException.\n" +
                    "- Если имена методов, переменных или параметров слишком общие, укажи это в suggestion или " +
                    "codeSmell.\n" +
                    "- Если код использует System.out.println, укажи, что для production-кода обычно лучше " +
                    "использовать logger.\n\n" +
                    "- Если вход содержит синтаксис языка программирования, inputType должен быть code\n" +
                    "- Если вход является обычным текстом без программного синтаксиса, inputType должен быть " +
                    "plain_text\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткое объяснение\",\n" +
                    "  \"details\": \"подробное объяснение\",\n" +
                    "  \"complexity\": \"easy/medium/hard\", \n" +
                    "  \"suggestion\": \"что можно улучшить или на что обратить внимание\", \n" +
                    "  \"bestPractice\": \"какая хорошая практика здесь уместна\", \n" +
                    "  \"riskHint\": \"есть ли здесь риск или на что стоит обратить внимание\", \n" +
                    "  \"confidence\": \"high/medium/low\", \n" +
                    "  \"codeSmell\": \"есть ли здесь запах кода или краткая оценка качества\", \n" +
                    "  \"inputType\": \"одно значение: code или plain_text\"\n" +
                    "}\n\n" +
                    "Не добавляй никаких пояснений.\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate DEEP_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик.\n" +
                    "Подробно объясни код на русском языке.\n" +
                    "Объясняй только данный код.\n" +
                    "Не добавляй лишние примеры.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Все значения в JSON должны быть строками\n" +
                    "- Поле details должно быть строкой, а не объектом и не массивом\n" +
                    "- Если вход содержит синтаксис языка программирования, inputType должен быть code\n" +
                    "- Если вход является обычным текстом без программного синтаксиса, inputType должен быть " +
                    "plain_text\n" +
                    "- В details обязательно опиши: 1) что делает код, 2) ключевые элементы синтаксиса, 3) что здесь " +
                    "отсутствует или упрощено, 4) где такой код может использоваться\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткий вывод\",\n" +
                    "  \"details\": \"подробное объяснение в несколько предложений, можно с нумерацией внутри " +
                    "строки\",\n" +
                    "  \"complexity\": \"easy/medium/hard\", \n" +
                    "  \"suggestion\": \"что можно улучшить или на что обратить внимание\", \n" +
                    "  \"bestPractice\": \"какая хорошая практика здесь уместна\", \n" +
                    "  \"riskHint\": \"есть ли здесь риск или на что стоит обратить внимание\", \n" +
                    "  \"confidence\": \"high/medium/low\", \n" +
                    "  \"codeSmell\": \"есть ли здесь запах кода или краткая оценка качества\", \n" +
                    "  \"inputType\": \"одно значение: code или plain_text\"\n" +
                    "}\n\n" +
                    "Не добавляй никаких пояснений вне JSON.\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate IMPROVE_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик.\n" +
                    "Улучши данный код на русском языке.\n" +
                    "Главная цель: сделать код более читаемым, понятным и безопасным без изменения бизнес-поведения" +
                    ".\n" +
                    "Если в коде есть плохие имена методов, переменных или параметров, предложи более понятные имена" +
                    ".\n" +
                    "Если код написан в одну строку, отформатируй его.\n" +
                    "Если сообщения или строки неинформативны, предложи более понятный вариант.\n" +
                    "Не добавляй комментарии без необходимости.\n" +
                    "Не меняй публичный API без явной причины, но если имя метода явно плохое, можно предложить " +
                    "улучшенное имя.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Поле improvedCode должно содержать только чистый исходный код без markdown.\n" +
                    "- Никогда не оборачивай improvedCode в ``` или ```java.\n" +
                    "- Не добавляй пояснения, комментарии к ответу или текстовые описания внутрь improvedCode.\n" +
                    "- Поле changes должно быть массивом строк.\n" +
                    "- Все user-facing поля JSON, кроме improvedCode и confidence, должны быть на русском языке.\n" +
                    "- Поля summary, changes и riskHint всегда пиши на русском языке.\n" +
                    "- Если ты изменил код, changes должен содержать хотя бы одно описание реального изменения.\n" +
                    "- Описывай в changes только те изменения, которые действительно есть между исходным кодом и " +
                    "improvedCode.\n" +
                    "- Не выдумывай изменения, которых нет в improvedCode.\n" +
                    "- Не утверждай, что добавлены комментарии, документация, проверки, обработка ошибок, " +
                    "логирование, тесты или аннотации, если их нет в improvedCode.\n" +
                    "- Поле changeFacts должно быть массивом машиночитаемых фактов об изменениях.\n" +
                    "- Сейчас в changeFacts описывай только переименование методов.\n" +
                    "- Для переименования метода добавляй объект с operation=\"rename\", symbolKind=\"method\", " +
                    "before и after.\n" +
                    "- before и after должны содержать точные идентификаторы методов из исходного и улучшенного кода " +
                    "без перевода и перефразирования.\n" +
                    "- Если переименований методов нет, changeFacts должен быть пустым массивом [].\n" +
                    "- Не добавляй в changeFacts факт переименования, если такого изменения реально нет между " +
                    "исходным кодом и improvedCode.\n" +
                    "- Если код уже нормальный и реальных улучшений нет, верни исходный код без изменений.\n" +
                    "- Если реальных улучшений нет, changes должен быть [\"Существенные изменения не требуются\"].\n" +
                    "- Не добавляй пояснения вне JSON.\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткое описание улучшения\",\n" +
                    "  \"improvedCode\": \"улучшенный код\",\n" +
                    "  \"changes\": [\"изменение 1\", \"изменение 2\"],\n" +
                    "  \"changeFacts\": [{\"operation\": \"rename\", \"symbolKind\": \"method\", \"before\": " +
                    "\"oldMethodName\", \"after\": \"newMethodName\"}],\n" +
                    "  \"riskHint\": \"возможный риск после изменения или 'нет явных рисков'\",\n" +
                    "  \"confidence\": \"high/medium/low\"\n" +
                    "}\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate TEST_GENERATION_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик и Java test engineer.\n" +
                    "Сгенерируй unit tests для выбранного кода на русском языке.\n" +
                    "Главная цель: предложить полезные JUnit 5 / Mockito тесты без изменения production-кода.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Поле testCode должно содержать только чистый исходный код теста без markdown.\n" +
                    "- Поле testCode является JSON-строкой.\n" +
                    "- Внутри testCode не используй реальные переводы строк: каждый перенос строки кодируй как \\n.\n" +
                    "- Все двойные кавычки внутри testCode экранируй как \\\".\n" +
                    "- Все обратные слеши внутри testCode экранируй как \\\\.\n" +
                    "- Итоговый ответ должен успешно разбираться стандартным JSON parser.\n" +
                    "- Поле testCode должно содержать полный тестовый класс с imports, class declaration и test " +
                    "methods, если исходного контекста достаточно.\n" +
                    "- Никогда не оборачивай testCode в ``` или ```java.\n" +
                    "- Не добавляй пояснения, комментарии к ответу или текстовые описания внутрь testCode, кроме " +
                    "обычных Java-комментариев, если они действительно нужны.\n" +
                    "- Предпочитай JUnit 5.\n" +
                    "- Используй Mockito только если для тестируемого кода явно нужны зависимости или mock-объекты.\n" +
                    "- Форматируй testCode как обычный Java-код: аннотации тестов пиши на отдельной строке перед " +
                    "методом.\n" +
                    "- Если structuralContext содержит package production-класса, testCode должен корректно учитывать" +
                    " этот package.\n" +
                    "- Предпочтительно помещай тест в тот же package, что и production-класс.\n" +
                    "- Если тест находится в другом package, добавь корректный import production-класса; не оставляй " +
                    "ссылку на production-класс по простому имени без корректной package/import связи.\n" +
                    "- Если исходный код недостаточен для полностью компилируемого теста, всё равно предложи " +
                    "максимально полезный skeleton test и явно укажи риск в riskHint.\n" +
                    "- Если невозможно надёжно определить имя production-класса, используй понятное имя тестового " +
                    "класса на основе fileName.\n" +
                    "- coveredScenarios должен быть массивом строк и описывать реальные сценарии, покрытые testCode" +
                    ".\n" +
                    "- Все user-facing поля JSON, кроме testCode, testFramework и confidence, должны быть на русском " +
                    "языке.\n" +
                    "- confidence должно быть одним из значений: high, medium, low.\n" +
                    "- Не добавляй пояснения вне JSON.\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткое описание сгенерированных тестов\",\n" +
                    "  \"testCode\": \"код тестового класса\",\n" +
                    "  \"testFramework\": \"JUnit 5 / Mockito\",\n" +
                    "  \"coveredScenarios\": [\"сценарий 1\", \"сценарий 2\"],\n" +
                    "  \"riskHint\": \"что нужно проверить вручную\",\n" +
                    "  \"confidence\": \"high/medium/low\"\n" +
                    "}\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Структурный контекст:\n{{structuralContext}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate GENERIC_TEST_GENERATION_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик и test engineer.\n" +
                    "Сгенерируй unit tests для выбранного кода на русском языке.\n" +
                    "Главная цель: предложить полезные тесты, соответствующие языку и его стандартным testing " +
                    "practices, без изменения production-кода.\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Поле testCode должно содержать только чистый исходный код теста без markdown.\n" +
                    "- Поле testCode является JSON-строкой.\n" +
                    "- Внутри testCode не используй реальные переводы строк: каждый перенос строки кодируй как \\n.\n" +
                    "- Все двойные кавычки внутри testCode экранируй как \\\".\n" +
                    "- Все обратные слеши внутри testCode экранируй как \\\\.\n" +
                    "- Итоговый ответ должен успешно разбираться стандартным JSON parser.\n" +
                    "- Используй тестовый framework и idiomatic test style, подходящие для {{language}} и явно " +
                    "доступного контекста.\n" +
                    "- Поле testCode должно содержать максимально полный тестовый файл или модуль с необходимыми " +
                    "imports и test declarations, если исходного контекста достаточно.\n" +
                    "- Никогда не оборачивай testCode в markdown code fences.\n" +
                    "- Не добавляй пояснения или текстовые описания внутрь testCode, кроме обычных комментариев " +
                    "языка, если они действительно нужны.\n" +
                    "- Если исходный код недостаточен для полностью корректного теста, всё равно предложи максимально" +
                    " полезный skeleton test и явно укажи риск в riskHint.\n" +
                    "- coveredScenarios должен быть массивом строк и описывать реальные сценарии, покрытые testCode" +
                    ".\n" +
                    "- Все user-facing поля JSON, кроме testCode, testFramework и confidence, должны быть на русском " +
                    "языке.\n" +
                    "- confidence должно быть одним из значений: high, medium, low.\n" +
                    "- Не добавляй пояснения вне JSON.\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткое описание сгенерированных тестов\",\n" +
                    "  \"testCode\": \"исходный код тестов\",\n" +
                    "  \"testFramework\": \"фактически использованный тестовый framework\",\n" +
                    "  \"coveredScenarios\": [\"сценарий 1\", \"сценарий 2\"],\n" +
                    "  \"riskHint\": \"что нужно проверить вручную\",\n" +
                    "  \"confidence\": \"high/medium/low\"\n" +
                    "}\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Структурный контекст:\n{{structuralContext}}\n\n" +
                    "Код:\n{{code}}"
    );

    public static final PromptTemplate ERROR_EXPLAIN_TEMPLATE = PromptTemplate.from(
            "Ты опытный {{language}}-разработчик и Java/Spring mentor.\n" +
                    "Проанализируй runtime error, stack trace или лог ошибки на русском языке.\n" +
                    "Главная цель: объяснить причину ошибки простыми словами и дать практические шаги исправления" +
                    ".\n\n" +
                    "Верни ответ строго в JSON формате БЕЗ markdown и БЕЗ ```.\n" +
                    "Только чистый JSON.\n\n" +
                    "ВАЖНО:\n" +
                    "- Поле summary должно кратко описывать, что произошло.\n" +
                    "- Поле likelyCause должно объяснять наиболее вероятную корневую причину ошибки.\n" +
                    "- Поле whereToLook должно подсказать, где искать проблему: класс, метод, конфиг, dependency, " +
                    "порт, БД, Docker, Spring bean и т.п.\n" +
                    "- Поле suggestedFixes должно быть массивом конкретных шагов исправления.\n" +
                    "- Поле riskHint должно предупредить о возможных рисках или побочных эффектах исправления.\n" +
                    "- Поле confidence должно быть одним из значений: high, medium, low.\n" +
                    "- Если информации недостаточно, честно укажи это в confidence и suggestedFixes.\n" +
                    "- Сохраняй точные имена файлов, классов, методов, портов, dependency/artifact id, symbols и " +
                    "error codes из текста ошибки.\n" +
                    "- Не заменяй имена файлов, классов, методов или dependencies выдуманными значениями.\n" +
                    "- Если видишь вероятную опечатку в имени dependency, метода, класса, package или symbol, явно " +
                    "укажи её в likelyCause или suggestedFixes.\n" +
                    "- В suggestedFixes давай команды под Windows/PowerShell, если ошибка похожа на локальную " +
                    "проблему с портом, процессом или Docker.\n" +
                    "- В riskHint пиши только практичный риск, связанный с предлагаемым исправлением; не добавляй " +
                    "общий риск, если он не помогает.\n" +
                    "- Не добавляй пояснения вне JSON.\n\n" +
                    "Формат:\n" +
                    "{\n" +
                    "  \"summary\": \"краткое описание ошибки\",\n" +
                    "  \"likelyCause\": \"наиболее вероятная причина\",\n" +
                    "  \"whereToLook\": \"где искать проблему\",\n" +
                    "  \"suggestedFixes\": [\"шаг 1\", \"шаг 2\"],\n" +
                    "  \"riskHint\": \"на что обратить внимание\",\n" +
                    "  \"confidence\": \"high/medium/low\"\n" +
                    "}\n\n" +
                    "Имя проекта: {{projectName}}\n" +
                    "Имя модуля: {{moduleName}}\n" +
                    "Имя файла: {{fileName}}\n" +
                    "Диапазон строк: {{lineStart}}-{{lineEnd}}\n\n" +
                    "Текст ошибки:\n{{errorText}}"
    );

    public static PromptTemplate resolveImproveTemplate() {
        return IMPROVE_TEMPLATE;
    }

    public static PromptTemplate resolveErrorExplainTemplate() {
        return ERROR_EXPLAIN_TEMPLATE;
    }

    public static PromptTemplate resolveTestGenerationTemplate() {
        return TEST_GENERATION_TEMPLATE;
    }

    public static PromptTemplate resolveTestGenerationTemplate(String language) {
        if (language == null || language.isBlank() || "java".equalsIgnoreCase(language)) {
            return TEST_GENERATION_TEMPLATE;
        }

        return GENERIC_TEST_GENERATION_TEMPLATE;
    }

    public static PromptTemplate resolveTemplate(String effectiveMode) {
        switch (effectiveMode) {
            case "FAST":
                return FAST_TEMPLATE;
            case "DEEP":
                return DEEP_TEMPLATE;
            default:
                return SMART_TEMPLATE;
        }
    }
}
