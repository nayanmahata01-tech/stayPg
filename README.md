# StayPG - PG Booking and Resident Management System

Nayan Mahata built StayPG for owners of paying guest accommodation and their residents. It tracks individual beds from discovery and booking through check-in, transfers, monthly rent and checkout. Owner and resident roles share one Java 21 Spring Boot MVC application with Thymeleaf, Spring Data JPA, Spring Security and MySQL.

## Run the release on Windows

Install a Java 21 JDK and MySQL Server 8.0 or later. To build from source, also install Maven 3.9 or later and Git. Run `java -version` and, for source builds, `mvn -version` to confirm Java 21. Choose a readable TrueType font containing the Indian rupee symbol, such as Noto Sans Regular.

1. Download `staypg-0.0.1-SNAPSHOT.jar` from the [GitHub Releases page](https://github.com/nayanmahata01-tech/stayPg/releases) into a new folder.
2. In MySQL, as a database administrator, create a separate database and user. Replace the password placeholder with a new local password before executing.

```sql
CREATE DATABASE staypg_demo CHARACTER SET utf8mb4;
CREATE USER 'staypg_demo'@'localhost' IDENTIFIED BY '<your-local-password>';
GRANT ALL PRIVILEGES ON staypg_demo.* TO 'staypg_demo'@'localhost';
```

3. In PowerShell, change to the JAR folder and set the environment for this process. Replace the font path if needed.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/staypg_demo'
$env:DB_USERNAME = 'staypg_demo'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'MySQL password' -AsSecureString)).Password
$env:STAYPG_PHOTO_DIR = Join-Path $env:LOCALAPPDATA 'StayPG\photos'
$env:STAYPG_RECEIPT_FONT = 'C:\Windows\Fonts\NotoSans-Regular.ttf'
Test-Path $env:STAYPG_RECEIPT_FONT
java -jar .\staypg-0.0.1-SNAPSHOT.jar --server.port=8081
```

4. Open <http://localhost:8081>. Select **Create account**, choose Owner or Resident, then sign in. Keep separate browser profiles for the two roles. Stop the server with Ctrl+C. Preserve the database and photo directory between runs. The app uses Hibernate schema updates and seeds Garden PG on startup.

## Build and test from source

From the repository root, run `mvn clean verify` on Java 21. The tests use in-memory H2. The executable JAR is `target/staypg-0.0.1-SNAPSHOT.jar`. With the same environment variables, start it using `java -jar .\target\staypg-0.0.1-SNAPSHOT.jar --server.port=8081`. The GitHub Actions Maven workflow runs the suite on pushes and pull requests.

## Five-minute walkthrough

As owner, open **My Properties > Add PG**, create Sunrise PG in BTM Layout, room 201 with two beds, INR 7500 rent and INR 4000 deposit. As resident, search BTM Layout with a 7500 budget and request 201-A. As owner, approve, check in, then mark the month's rent received. As resident, open My Rent and download the receipt. For transfers, maintenance, reviews, waitlists, settlement and CSV export, follow the detailed walkthroughs below.


## Launch from Eclipse

1. Start MySQL on localhost:3306. As a MySQL administrator, run the following once. Replace the example password before running it.

   ```sql
   CREATE DATABASE staypg CHARACTER SET utf8mb4;
   CREATE USER 'staypg_app'@'localhost' IDENTIFIED BY 'replace-with-your-local-password';
   GRANT ALL PRIVILEGES ON staypg.* TO 'staypg_app'@'localhost';
   ```

2. In Eclipse, open Window > Preferences > Java > Installed JREs. Add a Standard VM pointing to your JDK 21 directory and select it. Under Execution Environments, associate JavaSE-21 with that installation.
3. Use File > Import > Maven > Existing Maven Projects. Select the stayPG folder containing pom.xml, check the project, and click Finish. Wait for Maven dependency resolution.
4. Open Run > Run Configurations > Java Application and create a configuration. Set Project to the imported staypg project and Main class to workshop.staypg.StayPgApplication. Under JRE select JavaSE-21. Under Environment add DB_USERNAME=staypg_app and DB_PASSWORD with the password from step 1. For a different database address also set DB_URL to its JDBC URL. Click Apply and Run.
5. Open http://localhost:8080/ and sign in as **owner** with **Workshop123!**. Under Garden PG, Bengaluru, room 101 - Triple sharing, verify 101-A and 101-B show Occupied and 101-C shows Available.
6. Set 101-C to Reserved and click its Save button. Stop and relaunch the same Eclipse configuration. Confirm there are still three beds and 101-C shows Reserved. Set it back to Available to restore the initial demo.
7. Sign out and sign in as **resident** with **Workshop123!**. The home page identifies the resident. Visiting /owner/beds while signed in as resident should return HTTP 403.

## Follow a board request

Spring Security authenticates GET /owner/beds and requires the OWNER role. BoardController takes the username from the signed-in principal and asks BoardService for that owner's board. PgRepository queries PGs by owner. BedRepository queries beds through room.pg.owner. The service groups the results by PG and room inside a read transaction. The controller passes the groups to board.html, which renders the individual bed labels and status forms. Saving a status performs a separate POST whose lookup checks both the bed ID and the signed-in owner.

## Run the test

From the project folder run `mvn test` with JAVA_HOME pointing to JDK 21, or right-click the project in Eclipse and choose Run As > Maven test. BoardIsolationTest uses an in-memory H2 database.

## Booking approval demo

Use owner, resident and resident2 with the shared demo password Workshop123!.
Start with 101-C Available. As resident, open Search beds and search Indiranagar with maximum monthly rent 8000. Garden PG charges INR 8000 monthly plus INR 5000 refundable deposit, or INR 13000 at move-in.
Request 101-C for today or later. Open My Bookings to view or cancel a pending request. If you cancel, request it again before continuing.
Sign out and repeat as resident2. As owner open Pending requests from the bed board and approve one applicant. Verify the board shows Reserved. Sign in as each resident to see Approved or Closed with the reason. Use a fresh workshop database to repeat the complete demo after approval.

## Eclipse check-in demo

Relaunch StayPgApplication using the same Eclipse configuration and MySQL database. As owner, open the bed board. An existing approved booking for 101-C appears under Awaiting arrival. If there is none, complete the approval demo first.
Click Check in. Verify the arrival disappears, the bed shows Occupied, and Residents lists the username and check-in date under Garden PG and room 101. Sign in as that resident and open My Bookings to see Checked in.
The nullable checked_in_at column records arrival on the approved booking itself. Existing approvals with an empty timestamp are awaiting arrival.

## Eclipse checkout demo

1. Relaunch the existing StayPgApplication configuration in Eclipse with the same MySQL database. Start with a checked-in resident on 101-C (use the check-in demo if needed).
2. Sign in as owner and open Residents. Expand Check out, verify the resident, room and bed, then select Confirm checkout. The resident disappears from Residents and the bed board shows Available.
3. Sign in as the departing resident. My Bookings shows Checked out with both dates and the originally agreed rent and refundable deposit.
4. Sign in as resident2 and search Indiranagar for beds up to INR 8000. Request 101-C again and use the owner account to approve and check in the new resident.

Checkout adds a nullable checked_out_at timestamp to the existing booking. Previously checked-in bookings remain active until confirmed checkout.

## Monthly rent demo

Check in a resident, then open Rent from the owner bed board. Select the occupied month and mark rent as received. Garden PG charges the agreed INR 8000 for a full or partial month; the INR 5000 deposit is separate. Sign in as that resident and open My Rent to see Paid and the received date. After checkout or bed reuse, select the same month to see the original stay and payment.

## Owner listing demo in Eclipse

Launch the same application configuration. Sign in as owner and select My Properties > Add PG. Enter Sunrise PG, BTM Layout, room 201, sharing capacity 2, monthly rent 7500 and refundable deposit 4000. Save and select View bed board to see 201-A and 201-B available. Use Add room on the property card to create another room at the same prices.
Sign in as resident, search BTM Layout with a maximum rent of 7500, and request 201-A. Verify the INR 11500 move-in total. As owner approve the request; 201-B should still be Available. Continue with the check-in, rent and checkout demos above.

## Discovery, stay support and reviews

Open Create account from Sign in. Choose Owner or Resident. Existing demo logins are seeded into the account table with encoded passwords.

Set STAYPG_PHOTO_DIR in Eclipse to a persistent writable directory outside the repository. The default is .staypg/photos under the user home. Back up this directory with MySQL. Upload JPEG or PNG, up to ten per PG, 5 MiB and 12 megapixels each. The first image is the cover. For PDF receipts set STAYPG_RECEIPT_FONT to a readable TrueType font supporting the rupee symbol. The Windows default is C:/Windows/Fonts/NotoSans-Regular.ttf.

1. As owner, open My Properties and Edit details and photos for Garden PG. Enter house rules, select Wi-Fi and upload a cover photo.
2. As resident, filter for Indiranagar, INR 8000, sharing capacity 3 and Wi-Fi. Open Property details, save the PG and request a future India-time visit. Confirm it under Property visits.
3. Request 101-C, approve and check in. Report maintenance as resident and publish a property notice as owner. Start work and resolve the ticket with a note.
4. Mark rent received. Download the receipt from either Rent page. Compare the current and monthly figures in Owner overview.
5. Check out. In My Bookings choose Write or edit review. Reopen the PG details to see its verified rating. Maintenance history and the receipt remain accessible after checkout.

## Comparison, stay operations and external payments

1. From resident search, browse the property directory to include full PGs. Save two or three PGs and compare them on Saved PGs. Join a full PG's vacancy waitlist on its details page. Notifications link to live availability, visits and bookings. Subscribers stay on the list until they leave; a notification does not reserve a bed.
2. Owners can pause/resume a property on My Properties. Existing stays and pending approvals remain accessible. Paused listings cannot accept new bookings or visit requests.
3. Open Stay details from Residents (owner) or My Bookings (resident). Save a move-in checklist version and acknowledge it from each account. Edits create another version. Preview and confirm an available same-property bed transfer; the booking keeps its agreed price. Residents can update or withdraw their departure date. Owners see notices under Stay accounts and statements. Checkout remains manual.
4. In Deposit and utilities, record only money actually collected offline. Record a utility bill by category and billing month, then record payment when received. After checkout preview deductions, one line per item, e.g. `500 Cabinet repair`. Against INR 4000 actually collected the preview shows INR 3500 refunded. Confirm once the external refund is recorded. Residents can read their statement after checkout.
5. On Stay accounts and statements choose a PG and transaction month to download CSV. Only received rent, paid utilities, deposit collections and refunds affect cash totals. Deductions reduce the refund; they are not a second cash receipt. All amounts are whole INR.
