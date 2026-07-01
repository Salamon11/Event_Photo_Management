import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { GuestRegistration } from '../../../core/models/guest.model';

export interface TagGuestsDialogData {
  guests: GuestRegistration[];
  selectedUserIds: string[];
}

@Component({
  selector: 'app-tag-guests-dialog',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatDialogModule, MatButtonModule,
    MatCheckboxModule, MatFormFieldModule, MatInputModule, MatProgressSpinnerModule
  ],
  template: `
    <h2 mat-dialog-title>Tag Guests</h2>
    <mat-dialog-content>
      <mat-form-field appearance="outline" class="full-width">
        <mat-label>Search guests</mat-label>
        <input matInput [(ngModel)]="searchTerm" placeholder="Name or email">
      </mat-form-field>

      <div class="guest-list">
        @for (guest of filteredGuests(); track guest.userId) {
          <label class="guest-item">
            <mat-checkbox
              [checked]="isSelected(guest.userId)"
              (change)="toggleGuest(guest.userId, $event.checked)">
            </mat-checkbox>
            <div class="guest-info">
              <strong>{{ guest.guestName }}</strong>
              <span>{{ guest.email }}</span>
            </div>
          </label>
        } @empty {
          <p class="empty-text">No guests found for this event.</p>
        }
      </div>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button (click)="dialogRef.close()">Cancel</button>
      <button mat-flat-button color="primary" (click)="save()" [disabled]="selectedIds.size === 0">
        Tag {{ selectedIds.size }} Guest(s)
      </button>
    </mat-dialog-actions>
  `,
  styles: [`
    .full-width { width: 100%; margin-bottom: 12px; }
    .guest-list { max-height: 320px; overflow-y: auto; }
    .guest-item { display: flex; align-items: center; gap: 8px; padding: 8px 0; cursor: pointer; }
    .guest-info { display: flex; flex-direction: column; }
    .guest-info span { font-size: 12px; color: #666; }
    .empty-text { color: #888; text-align: center; padding: 24px; }
  `]
})
export class TagGuestsDialogComponent {
  searchTerm = '';
  selectedIds = new Set<string>();

  constructor(
    public dialogRef: MatDialogRef<TagGuestsDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: TagGuestsDialogData
  ) {
    data.selectedUserIds.forEach(id => this.selectedIds.add(id));
  }

  filteredGuests(): GuestRegistration[] {
    const term = this.searchTerm.toLowerCase();
    if (!term) return this.data.guests;
    return this.data.guests.filter(g =>
      g.guestName.toLowerCase().includes(term) || g.email.toLowerCase().includes(term)
    );
  }

  isSelected(userId: string): boolean {
    return this.selectedIds.has(userId);
  }

  toggleGuest(userId: string, checked: boolean): void {
    if (checked) {
      this.selectedIds.add(userId);
    } else {
      this.selectedIds.delete(userId);
    }
  }

  save(): void {
    this.dialogRef.close(Array.from(this.selectedIds));
  }
}
