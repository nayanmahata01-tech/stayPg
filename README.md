# StayPG workshop - milestone 2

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
