# Time Servlet (Tomcat) — ДЗ №1

## Вимоги
- JDK 17+
- Maven 3.9+ (або збірка WAR з IDE)
- Tomcat 9+ (бо використовується `javax.servlet.*`)

## Як зібрати WAR
У корені проєкту:

```bash
mvn clean package
```

Після цього зʼявиться файл:
- `target/time-servlet.war`

## Як задеплоїти в Tomcat
1. Зупини Tomcat, якщо він запущений.
2. Скопіюй `target/time-servlet.war` у папку `TOMCAT_HOME/webapps/`.
3. Запусти Tomcat.
4. Відкрий:
   - `http://localhost:8080/time-servlet/time`

> Якщо хочеш мати рівно `http://localhost:8080/time`, задеплой як ROOT:
> - перейменуй WAR у `ROOT.war` перед копіюванням у `webapps/`.

## Перевірка
- **UTC за замовчуванням**: `/time`
- **З query-параметром**: `/time?timezone=UTC+2`
- **Некоректний timezone**: `/time?timezone=BAD` → HTTP 400 + `Invalid timezone`

## Cookie
- Cookie називається **`lastTimezone`**
- Якщо `timezone` не передано, сервлет пробує взяти timezone з cookie

## Де що лежить
- `src/main/java/com/example/TimeServlet.java`
- `src/main/java/com/example/TimezoneValidateFilter.java`
- `src/main/webapp/WEB-INF/web.xml`
- `src/main/resources/templates/time.html`

