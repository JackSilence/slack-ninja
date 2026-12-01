package ninja.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ninja.consts.Zone;
import ninja.util.Cast;
import ninja.util.Check;
import ninja.util.Gson;
import ninja.util.Slack;
import ninja.util.Utils;

@RestController
public class NASAController extends BaseController {
	private static final String API_URL = "https://science.nasa.gov/wp-json/wp/v2/apod-basic/%s";

	private static final String WEB_URL = "http://sprite.phys.ncku.edu.tw/astrolab/mirrors/apod/ap%s.html";

	private static final LocalDate START_DATE = LocalDate.parse( "1995-06-16" );

	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern( "yyMMdd" );

	@PostMapping( "/apod" )
	@Async
	public void apod( @RequestParam String command, @RequestParam String text, @RequestParam( RESPONSE_URL ) String url ) {
		LocalDate now = LocalDate.now( ZoneId.of( Zone.NEW_YORK ) ), date = text.isEmpty() ? now : LocalDate.parse( text );

		Check.expr( !date.isBefore( START_DATE ) && !date.isAfter( now ), "Date must be between Jun 16, 1995 and today." );

		var result = Gson.from( Utils.call( String.format( API_URL, date.format( DATE_TIME_FORMATTER ) ) ), Map.class );

		String title = Cast.string( result, "title" ), link = String.format( WEB_URL, date.format( DATE_TIME_FORMATTER ) );

		try {
			org.jsoup.Jsoup.connect( link ).timeout( 3000 ).ignoreContentType( true ).execute();

		} catch ( Exception e ) {
			link = Cast.string( result, "permalink" );

		}

		message( Slack.attachment( title, link ).setImageUrl( Cast.string( result, "hdurl" ) ), command, text, url );
	}

	public void apod( String command, String url ) {
		apod( command, StringUtils.EMPTY, url );
	}
}